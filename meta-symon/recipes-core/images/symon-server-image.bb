SUMMARY = "SyMoNeuRaL server image"
LICENSE = "MIT"

require recipes-core/images/core-image-minimal.bb

IMAGE_FEATURES:remove = "package-management"

IMAGE_INSTALL:append = " \
    packagegroup-symon-base \
    packagegroup-core-x11-xserver \
    packagegroup-symon-remote \
    packagegroup-symon-desktop \
    packagegroup-symon-net \
    packagegroup-symon-storage \
    packagegroup-symon-tools \
"

inherit uki
WKS_FILE = "efi-uki-bootdisk.wks.in"
DEPENDS += "${@'sbsigntool-native' if d.getVar('UKI_SB_KEY') else ''}"
