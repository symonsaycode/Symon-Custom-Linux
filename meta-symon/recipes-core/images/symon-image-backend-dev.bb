SUMMARY = "Symon backend for development with the extensible SDK"
DESCRIPTION = "The backend image with a writable root filesystem, as the \
target of 'devtool deploy-target'. Build the extensible SDK from this image."

require symon-image-backend.bb
require symon-image-dev.inc

IMAGE_CLASSES:append:pn-symon-image-backend-dev = " extrausers"

IMAGE_FEATURES:remove = "read-only-rootfs"
