require conf/machine/genericx86-64.conf
MACHINEOVERRIDES =. "genericx86-64:"

EFI_PROVIDER = "systemd-boot"

MACHINE_ESSENTIAL_EXTRA_RDEPENDS += "efibootmgr zram"
MACHINE_ESSENTIAL_EXTRA_RRECOMMENDS += "kernel-modules linux-firmware"

XSERVER = "${XSERVER_X86_BASE} ${XSERVER_X86_EXT} ${XSERVER_X86_MODESETTING}"
