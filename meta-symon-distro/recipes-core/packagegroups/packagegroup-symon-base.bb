SUMMARY = "SyMoNeuRaL base system (Arch base without pacman)"
LICENSE = "MIT"

inherit packagegroup

RDEPENDS:${PN} = " \
    base-files bash bzip2 coreutils file findutils gawk gettext glibc grep gzip \
    iproute2 iputils libgcc pciutils procps psmisc sed shadow systemd tar \
    util-linux xz \
"
