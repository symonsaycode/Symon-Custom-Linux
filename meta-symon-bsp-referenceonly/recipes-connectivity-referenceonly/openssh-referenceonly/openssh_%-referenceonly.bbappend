# The MSI's root filesystem is read-only, so its SSH host keys live on /data.
PACKAGE_ARCH:symon-msi = "${MACHINE_ARCH}"
OPENSSH_HOST_KEY_DIR_READONLY_CONFIG:symon-msi = "/data/ssh"

do_install:append:symon-msi() {
    install -d ${D}${systemd_system_unitdir}/sshdgenkeys.service.d
    printf '[Unit]\nRequiresMountsFor=/data\n' > ${D}${systemd_system_unitdir}/sshdgenkeys.service.d/10-symon.conf
}
