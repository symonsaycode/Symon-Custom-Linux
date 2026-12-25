# Access for 'bitbake <image> -c testimage': root logs in over SSH without a
# password. For the bench and QEMU, never deployed.

inherit testimage

IMAGE_FEATURES += "allow-empty-password empty-root-password allow-root-login post-install-logging"

TEST_SUITES = "ping ssh systemd uki symon engine"
# QEMU's default address with this distro's SSH port. On real hardware set
# TEST_TARGET = "simpleremote" and the machine's own address.
TEST_TARGET_IP ?= "${@'' if d.getVar('TEST_TARGET') == 'simpleremote' else '192.168.7.2:22222'}"
