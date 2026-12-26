SUMMARY = "AMD processor microcode as an early-boot archive"
DESCRIPTION = "Packs the AMD microcode from linux-firmware into the cpio layout \
the kernel loads microcode from before anything else runs. uki.bbclass puts \
the archive into the unified kernel image."
HOMEPAGE = "https://git.kernel.org/pub/scm/linux/kernel/git/firmware/linux-firmware.git"
LICENSE = "LicenseRef-Firmware-amd-ucode"
LIC_FILES_CHKSUM = "file://LICENSES/LICENSE.amd-ucode;md5=450f217aadc787514165e9568652d700"
NO_GENERIC_LICENSE[Firmware-amd-ucode] = "LICENSES/LICENSE.amd-ucode"

SRC_URI = "${KERNELORG_MIRROR}/linux/kernel/firmware/linux-firmware-${PV}.tar.xz"
SRC_URI[sha256sum] = "c87e3991a53c78308c1eaa96d2ccf546980593eb09831fdba0a100acde37500c"

S = "${UNPACKDIR}/linux-firmware-${PV}"

COMPATIBLE_HOST = "(i.86|x86_64).*-linux"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit deploy nopackages

do_configure[noexec] = "1"

do_compile() {
	install -d ${B}/early/kernel/x86/microcode
	cat ${S}/amd-ucode/microcode_amd*.bin > ${B}/early/kernel/x86/microcode/AuthenticAMD.bin
	cd ${B}/early
	find . -exec touch -h -d @${SOURCE_DATE_EPOCH} {} +
	find . | sort | cpio --quiet -o -H newc -R 0:0 --reproducible > ${B}/microcode.cpio
}

do_install[noexec] = "1"

do_deploy() {
	install -m 0644 ${B}/microcode.cpio ${DEPLOYDIR}/microcode_${PV}.cpio
	ln -sf microcode_${PV}.cpio ${DEPLOYDIR}/microcode.cpio
}
addtask deploy before do_build after do_compile
