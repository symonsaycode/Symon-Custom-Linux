# Additions to uki.bbclass for the Symon machines: CPU microcode inside the
# unified kernel image, and the signing tool when Secure Boot keys are set.

UKI_MICROCODE ?= ""
UKIFY_CMD:append = "${@' --microcode=${DEPLOY_DIR_IMAGE}/microcode.cpio' if d.getVar('UKI_MICROCODE') else ''}"
do_uki[depends] += "${@'${UKI_MICROCODE}:do_deploy' if d.getVar('UKI_MICROCODE') else ''}"

DEPENDS += "${@'sbsigntool-native' if d.getVar('UKI_SB_KEY') else ''}"
