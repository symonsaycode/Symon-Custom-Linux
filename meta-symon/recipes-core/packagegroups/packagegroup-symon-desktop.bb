SUMMARY = "SyMoNeuRaL desktop package group"
LICENSE = "MIT"

# Yocto renames some of these libraries at build time (libpulse becomes libpulse0).
# A group may only name those if it is not marked as fit for every CPU.
PACKAGE_ARCH = "${TUNE_PKGARCH}"

inherit packagegroup

RDEPENDS:${PN} = " \
    xrdp xorgxrdp openbox konsole bluedevil bluez5 pipewire pipewire-alsa pipewire-jack \
    pipewire-pulse gstreamer1.0-pipewire wireplumber libpulse alsa-utils xdg-utils \
"
