SUMMARY = "Symon frontend: the Alienware desktop and remote access"
DESCRIPTION = "Production image for the frontend: X11 desktop with xrdp. \
/home and MinIO storage (/var/lib/minio) are separate partitions."
LICENSE = "MIT"

inherit symon-image

IMAGE_CLASSES:append:pn-symon-image-frontend = " extrausers"

COMPATIBLE_MACHINE = "symon-alien"

IMAGE_FEATURES:remove = "package-management"

SYMON_LISTEN_PORTS += "28673"

IMAGE_INSTALL:append = " \
    packagegroup-core-x11-xserver \
    packagegroup-symon-remote \
    packagegroup-symon-desktop \
    packagegroup-symon-net \
    packagegroup-symon-storage \
    packagegroup-symon-tools \
"
