require conf/machine/genericx86-64.conf
MACHINEOVERRIDES =. "genericx86-64:symon-pc:"

MACHINE_FEATURES:remove = "pcbios"

# Boot chain: UEFI firmware, systemd-boot, then one unified kernel image that
# holds the kernel, initramfs, command line and CPU microcode. wic looks for
# "uki" in IMAGE_CLASSES, so the class is enabled here and not in the images.
EFI_PROVIDER = "systemd-boot"
INITRAMFS_IMAGE ?= "core-image-minimal-initramfs"
# Only what finds and starts the root partition. Yocto's default adds live CD and
# installer parts, which mount every partition of every disk as writable. That
# keeps a read-only root from mounting, and touches other systems on the machine.
INITRAMFS_SCRIPTS = "initramfs-framework-base initramfs-module-udev initramfs-module-rootfs"
IMAGE_CLASSES:append = "${@'' if d.getVar('PN') == d.getVar('INITRAMFS_IMAGE') else ' uki symon-uki'}"
UKI_FILENAME = "${IMAGE_BASENAME}.efi"
# The label is set in files/wic/*.wks.in. The initramfs waits this many seconds
# for the root disk; it ignores the kernel's own "rootwait".
UKI_CMDLINE = "roottimeout=30 root=LABEL=symon-root ${@bb.utils.contains('IMAGE_FEATURES', 'read-only-rootfs', 'ro', '', d)}"
WKS_FILE_DEPENDS_BOOTLOADERS:symon-pc = "systemd-boot"

MACHINE_EXTRA_RDEPENDS += "efibootmgr zram"

XSERVER = "${XSERVER_X86_BASE} ${XSERVER_X86_EXT} ${XSERVER_X86_MODESETTING}"
