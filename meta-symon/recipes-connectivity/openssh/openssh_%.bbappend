do_install:append() {
    sed -i 's/^#Port 22$/Port 22222/' ${D}${sysconfdir}/ssh/sshd_config
}
