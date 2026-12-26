SUMMARY = "SyMoNeuRaL server package groups"
LICENSE = "MIT"

# Yocto renames some of these libraries at build time (libfido2 becomes libfido2-1).
# A group may only name those if it is not marked as fit for every CPU.
PACKAGE_ARCH = "${TUNE_PKGARCH}"

inherit packagegroup

# Building any image builds what every list in this recipe names, whether the
# image uses the list or not. So the desktop has a recipe of its own.
PACKAGES = "${PN}-remote ${PN}-net ${PN}-storage ${PN}-tools"

RDEPENDS:${PN}-remote = "openssh wireguard-tools nftables"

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
