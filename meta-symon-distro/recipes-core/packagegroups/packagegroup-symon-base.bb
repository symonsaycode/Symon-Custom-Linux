SUMMARY = "SyMoNeuRaL base system (Arch base without pacman)"
LICENSE = "MIT"

inherit packagegroup

RDEPENDS:${PN} = " \
    base-files bash bzip2 coreutils file findutils gawk gettext glibc grep gzip \
    iproute2 iproute2-bridge iproute2-genl iproute2-ifstat iproute2-lnstat \
    iproute2-nstat iproute2-rtacct iproute2-ss iproute2-tc iputils libgcc pciutils \
    procps psmisc sed shadow systemd tar util-linux xz \
"
