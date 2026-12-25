# sshd runs as a service on port 22222; a socket unit would ignore the Port
# setting.
PACKAGECONFIG:remove = "systemd-sshd-socket-mode"
PACKAGECONFIG:append = " systemd-sshd-service-mode"

do_install:append() {
    install -d ${D}${sysconfdir}/ssh/sshd_config.d
    echo "Port 22222" > ${D}${sysconfdir}/ssh/sshd_config.d/10-symon.conf
}

FILES:${PN}-sshd += "${sysconfdir}/ssh/sshd_config.d"
