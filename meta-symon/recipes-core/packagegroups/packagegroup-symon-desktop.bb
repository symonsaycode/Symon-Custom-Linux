SUMMARY = "SyMoNeuRaL desktop package group"
LICENSE = "MIT"

inherit packagegroup

RDEPENDS:${PN} = " \
    xrdp xorgxrdp openbox konsole bluedevil bluez5 pipewire pipewire-alsa pipewire-jack \
    pipewire-pulse gstreamer1.0-pipewire wireplumber libpulse alsa-utils xdg-utils \
"
