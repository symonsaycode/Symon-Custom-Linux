do_install:append() {
    sed -i 's/^port=3389$/port=28673/' ${D}${sysconfdir}/xrdp/xrdp.ini
}
