SUMMARY = "Symon backend: the MSI inference engine, read-only"
DESCRIPTION = "Production image for the backend. The root filesystem is \
read-only; models, keys and caches live on the /data partition."
LICENSE = "MIT"

inherit symon-image

IMAGE_CLASSES:append:pn-symon-image-backend = " extrausers"

COMPATIBLE_MACHINE = "symon-msi"

IMAGE_FEATURES += "read-only-rootfs"
IMAGE_FEATURES:remove = "package-management"

IMAGE_INSTALL:append = " \
    packagegroup-symon-remote \
    packagegroup-symon-net \
    packagegroup-symon-storage \
    packagegroup-symon-tools \
    symon-tabbyapi \
"
