# sshd runs as a service on port 22222; a socket unit would ignore the Port
# setting. Read-only images keep their host keys on the data partition.
PACKAGECONFIG:remove = "systemd-sshd-socket-mode"
PACKAGECONFIG:append = " systemd-sshd-service-mode"

OPENSSH_HOST_KEY_DIR_READONLY_CONFIG = "/data/ssh"

do_install:append() {
    install -d ${D}${sysconfdir}/ssh/sshd_config.d ${D}${systemd_system_unitdir}/sshdgenkeys.service.d
    echo "Port 22222" > ${D}${sysconfdir}/ssh/sshd_config.d/10-symon.conf
    printf '[Unit]\nRequiresMountsFor=/data\n' > ${D}${systemd_system_unitdir}/sshdgenkeys.service.d/10-symon.conf
}

FILES:${PN}-sshd += "${sysconfdir}/ssh/sshd_config.d"
