SUMMARY = "Symon frontend with access for automated tests"
DESCRIPTION = "The frontend image as shipped, plus the root login that \
'bitbake symon-image-frontend-test -c testimage' needs."

require symon-image-frontend.bb
require symon-image-test.inc
