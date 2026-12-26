SUMMARY = "Symon frontend with access for automated tests"
DESCRIPTION = "The frontend image with the root login that \
'bitbake symon-image-frontend-test -c testimage' needs, without the named login user."

require symon-image-frontend.bb
require symon-image-test.inc
