#
# SPDX-License-Identifier: MIT
#

from oeqa.runtime.case import OERuntimeTestCase
from oeqa.core.decorator.depends import OETestDepends
from oeqa.core.decorator.data import skipIfNotInDataVar, skipIfNotMachine


class SymonTest(OERuntimeTestCase):

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    @skipIfNotInDataVar('IMAGE_FEATURES', 'read-only-rootfs', 'The root filesystem of this image is writable')
    def test_root_read_only(self):
        status, output = self.target.run('touch /symon-test')
        self.assertNotEqual(status, 0, 'The root filesystem accepted a write')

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

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    def test_listening_ports(self):
        status, output = self.target.run('ss -Hltn')
        self.assertEqual(status, 0, output)
        addresses = (fields[3] for line in output.splitlines() if len(fields := line.split()) >= 4)
        ports = {a.rsplit(':', 1)[1] for a in addresses if not a.startswith(('127.', '[::1]'))}
        unexpected = ports - set(self.td.get('SYMON_LISTEN_PORTS', '').split())
        self.assertFalse(unexpected, 'Unexpected listening TCP ports: %s' % sorted(unexpected))
