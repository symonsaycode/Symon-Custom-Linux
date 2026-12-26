SUMMARY = "Symon backend with access for automated tests"
DESCRIPTION = "The backend image with the root login that \
'bitbake symon-image-backend-test -c testimage' needs, without the named login user."

require symon-image-backend.bb
require symon-image-test.inc
