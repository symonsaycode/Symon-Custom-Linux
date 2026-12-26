FILESEXTRAPATHS:prepend:symon-pc := "${THISDIR}/files:"

SRC_URI:append:symon-pc = " file://symon-kmeta;type=kmeta;destsuffix=symon-kmeta"

KERNEL_FEATURES:append:symon-msi = " bsp/symon/symon-msi.scc"
KERNEL_FEATURES:append:symon-alien = " bsp/symon/symon-alien.scc"
