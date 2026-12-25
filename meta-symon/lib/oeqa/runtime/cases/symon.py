#
# SPDX-License-Identifier: MIT
#

import base64
import hashlib
import subprocess
import time

from oeqa.runtime.case import OERuntimeTestCase
from oeqa.core.decorator.depends import OETestDepends
from oeqa.core.decorator.data import skipIfNotInDataVar, skipIfNotMachine, skipIfQemu


class SymonTest(OERuntimeTestCase):

    def _ssh_host_key_fingerprints(self):
        result = subprocess.run(
            ['ssh-keyscan', '-T', '5', '-p', '22222', self.target.ip],
            stdout=subprocess.PIPE,
            stderr=subprocess.DEVNULL,
            text=True,
            timeout=10,
        )
        fingerprints = {}
        for line in result.stdout.splitlines():
            fields = line.split()
            # Lines with a # only name the server's version.
            if len(fields) >= 3 and fields[0] != '#':
                key_type, encoded_key = fields[1:3]
                key = base64.b64decode(encoded_key, validate=True)
                digest = base64.b64encode(hashlib.sha256(key).digest()).decode('ascii').rstrip('=')
                fingerprints[key_type] = 'SHA256:' + digest
        return fingerprints

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    @skipIfNotInDataVar('IMAGE_FEATURES', 'read-only-rootfs', 'The root filesystem of this image is writable')
    def test_root_read_only(self):
        status, output = self.target.run(
            """awk '$2 == "/" { options = $4; found = 1 } END { if (!found) exit 1; print options }' /proc/mounts"""
        )
        self.assertEqual(status, 0, output)
        self.assertIn('ro', output.strip().split(','), 'The root filesystem is not mounted read-only')

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    @skipIfNotMachine('symon-msi', 'Only the backend has a /data partition')
    def test_data_partition(self):
        status, output = self.target.run('mountpoint /data && touch /data/.symon-test && rm /data/.symon-test')
        self.assertEqual(status, 0, output)

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    @skipIfNotInDataVar('IMAGE_FEATURES', 'read-only-rootfs', 'Host keys of this image live in /etc/ssh')
    def test_ssh_host_keys_persist(self):
        status, output = self.target.run('ls /data/ssh/ssh_host_*_key')
        self.assertEqual(status, 0, output)

    @skipIfQemu()
    @OETestDepends(['ssh.SSHTest.test_ssh'])
    def test_ssh_host_key_fingerprints_survive_reboot(self):
        before = self._ssh_host_key_fingerprints()
        self.assertTrue(before, 'No SSH host keys were found on port 22222 before reboot')

        status, boot_id = self.target.run(
            'cat /proc/sys/kernel/random/boot_id', timeout=10
        )
        self.assertEqual(status, 0, boot_id)
        boot_id = boot_id.strip()
        self.assertTrue(boot_id, 'Could not read the initial boot ID')

        status, output = self.target.run(
            'systemctl reboot --no-block', timeout=10, ignore_ssh_fails=True
        )
        self.assertIn(status, (0, 255), output)

        deadline = time.monotonic() + 300
        last_output = ''
        while time.monotonic() < deadline:
            status, last_output = self.target.run(
                'cat /proc/sys/kernel/random/boot_id',
                timeout=10,
                ignore_ssh_fails=True,
            )
            if status == 0 and last_output.strip() != boot_id:
                status, last_output = self.target.run(
                    'true', timeout=10, ignore_ssh_fails=True
                )
                if status == 0:
                    after = self._ssh_host_key_fingerprints()
                    if after:
                        self.assertEqual(
                            after,
                            before,
                            'SSH host key fingerprints changed across reboot',
                        )
                        return
            time.sleep(5)

        self.fail('The target did not reboot and restore SSH on port 22222: %s' % last_output)

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    def test_listening_ports(self):
        status, output = self.target.run('ss -Hltn')
        self.assertEqual(status, 0, output)
        addresses = (fields[3] for line in output.splitlines() if len(fields := line.split()) >= 4)
        ports = {a.rsplit(':', 1)[1] for a in addresses if not a.startswith(('127.', '[::1]'))}
        unexpected = ports - set(self.td.get('SYMON_LISTEN_PORTS', '').split())
        self.assertFalse(unexpected, 'Unexpected listening TCP ports: %s' % sorted(unexpected))
