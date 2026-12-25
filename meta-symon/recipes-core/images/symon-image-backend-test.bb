SUMMARY = "Symon backend with access for automated tests"
DESCRIPTION = "The backend image as shipped, plus the root login that \
'bitbake symon-image-backend-test -c testimage' needs."

require symon-image-backend.bb
require symon-image-test.inc
