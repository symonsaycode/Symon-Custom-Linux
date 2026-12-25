SUMMARY = "Smallest bootable Symon image: base system, network and SSH"
DESCRIPTION = "Bring-up and smoke tests on any machine, including qemux86-64. \
Root logs in without a password."
LICENSE = "MIT"

inherit symon-image
require symon-image-test.inc

IMAGE_INSTALL:append = " packagegroup-symon-net"
