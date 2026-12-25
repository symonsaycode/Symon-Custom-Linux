SUMMARY = "Symon backend for development"
DESCRIPTION = "The backend image with a writable root filesystem and on-target \
development tools. Build the SDKs from this image."

require symon-image-backend.bb
require symon-image-dev.inc

IMAGE_FEATURES:remove = "read-only-rootfs"
IMAGE_INSTALL:append = " packagegroup-symon-clients"
