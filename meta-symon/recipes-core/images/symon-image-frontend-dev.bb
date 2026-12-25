SUMMARY = "Symon frontend for development with the extensible SDK"
DESCRIPTION = "The frontend image as the target of 'devtool deploy-target'. \
Build the extensible SDK from this image."

require symon-image-frontend.bb
require symon-image-dev.inc

IMAGE_CLASSES:append:pn-symon-image-frontend-dev = " extrausers"
