SUMMARY = "SyMoNeuRaL server package groups"
LICENSE = "MIT"

inherit packagegroup

PACKAGES = "${PN}-remote ${PN}-desktop ${PN}-net ${PN}-storage ${PN}-tools ${PN}-clients"

RDEPENDS:${PN}-remote = "openssh wireguard-tools nftables"

RDEPENDS:${PN}-desktop = " \
    xrdp xorgxrdp konsole bluedevil bluez5 pipewire pipewire-alsa pipewire-jack \
    pipewire-pulse gstreamer1.0-pipewire wireplumber libpulse alsa-utils xdg-utils \
"

RDEPENDS:${PN}-net = " \
    networkmanager wpa-supplicant iw wireless-regdb ethtool bind-utils dnsmasq \
    ldns ndisc6 nmap tcpdump rsync lftp curl wget \
"

RDEPENDS:${PN}-storage = " \
    btrfs-tools cryptsetup dosfstools e2fsprogs exfatprogs f2fs-tools fatresize \
    gptfdisk hdparm lsscsi lvm2 mdadm mmc-utils mtools nbd-client nbd-server nfs-utils \
    nilfs-utils ntfs-3g-ntfsprogs nvme-cli iscsi-initiator-utils parted sdparm \
    sg3-utils smartmontools squashfs-tools xfsprogs \
"

RDEPENDS:${PN}-tools = " \
    sudo nano vim less man-db man-pages mc tmux screen zsh pv diffutils dmidecode \
    usbutils usbmuxd bolt gpm libfido2 libusb-compat pcsc-lite tpm2-tools tpm2-tss \
    testdisk ddrescue terminus-font-consolefonts git python3 unzip zstd lz4 \
"

RDEPENDS:${PN}-clients = "python3 python3-openai python3-anthropic"
