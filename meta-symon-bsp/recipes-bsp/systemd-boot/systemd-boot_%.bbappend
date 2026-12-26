# Secure Boot: sign the boot loader with the key that signs the unified kernel
# image (UKI_SB_KEY and UKI_SB_CERT, see uki.bbclass).
UKI_SB_KEY ??= ""
UKI_SB_CERT ??= ""

PACKAGE_ARCH:symon-pc = "${MACHINE_ARCH}"
DEPENDS:append:symon-pc = "${@' sbsigntool-native' if d.getVar('UKI_SB_KEY') else ''}"

do_deploy:append:symon-pc() {
	if [ -n "${UKI_SB_KEY}" ]; then
		for efi in ${DEPLOYDIR}/systemd-boot*.efi; do
			sbsign --key "${UKI_SB_KEY}" --cert "${UKI_SB_CERT}" --output $efi $efi
		done
	fi
}
do_deploy[file-checksums] += "${@'${UKI_SB_KEY}:True ${UKI_SB_CERT}:True' if d.getVar('UKI_SB_KEY') else ''}"
