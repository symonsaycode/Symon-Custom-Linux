# The image to use with the extensible SDK: 'devtool deploy-target' copies a
# build to it as root over SSH, and it has the debugger and profiler ends that
# the SDK's tools attach to. Root logs in without a password: for the bench,
# never deployed.

IMAGE_FEATURES += "tools-debug tools-profile allow-empty-password empty-root-password allow-root-login"
# Room for deployed builds, in KiB.
IMAGE_ROOTFS_EXTRA_SPACE = "8388608"
