# Base for every Symon image: boot, the Arch-style base system, the machine's
# own packages and SSH.

inherit core-image

IMAGE_INSTALL = "packagegroup-core-boot packagegroup-machine-base packagegroup-symon-base ${CORE_IMAGE_EXTRA_INSTALL}"
IMAGE_FEATURES += "ssh-server-openssh"

# TCP ports the image may listen on beyond loopback; the runtime tests check it.
SYMON_LISTEN_PORTS ?= "22222"

# NetworkManager sets the addresses; keep networkd from asking for them as well.
mask_networkd_wired() {
    if [ -e ${IMAGE_ROOTFS}${systemd_system_unitdir}/NetworkManager.service ]; then
        install -d ${IMAGE_ROOTFS}${sysconfdir}/systemd/network
        ln -sf /dev/null ${IMAGE_ROOTFS}${sysconfdir}/systemd/network/80-wired.network
    fi
}
ROOTFS_POSTPROCESS_COMMAND += "mask_networkd_wired"

# A WireGuard config named in local.conf is built in and brought up at boot.
# It holds a private key, so it never lives in a layer.
SYMON_WIREGUARD_CONF ?= ""

install_wireguard_conf() {
    if [ -n "${SYMON_WIREGUARD_CONF}" ] && [ -e ${IMAGE_ROOTFS}${systemd_system_unitdir}/wg-quick@.service ]; then
        tunnel=$(basename "${SYMON_WIREGUARD_CONF}" .conf)
        install -D -m 0600 "${SYMON_WIREGUARD_CONF}" "${IMAGE_ROOTFS}${sysconfdir}/wireguard/$tunnel.conf"
        install -d ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/multi-user.target.wants
        ln -sf ${systemd_system_unitdir}/wg-quick@.service \
            "${IMAGE_ROOTFS}${sysconfdir}/systemd/system/multi-user.target.wants/wg-quick@$tunnel.service"
    fi
}
ROOTFS_POSTPROCESS_COMMAND += "install_wireguard_conf"
do_rootfs[file-checksums] += "${@'${SYMON_WIREGUARD_CONF}:True' if d.getVar('SYMON_WIREGUARD_CONF') else ''}"
