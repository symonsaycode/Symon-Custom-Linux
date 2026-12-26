SUMMARY = "Fast event loop for asyncio, built on libuv"
HOMEPAGE = "https://github.com/MagicStack/uvloop"
LICENSE = "Apache-2.0 OR MIT"
LIC_FILES_CHKSUM = "file://LICENSE-APACHE;md5=bb92739ddad0a2811957bd98bdb90474 \
                    file://LICENSE-MIT;md5=489c8bc34154e4b59f5c58e664f7d70f"

SRC_URI[sha256sum] = "5249873ab53a31c2593c5edcfe0cbb334c733b3f15740e0b8576bb3b66c7ce3b"

DEPENDS = "libuv"

inherit pypi python_setuptools_build_meta cython

# Use Yocto's libuv instead of compiling the copy that comes with uvloop.
do_configure:append() {
    printf '[build_ext]\nuse_system_libuv = 1\n' > ${S}/setup.cfg
}

RDEPENDS:${PN} += "python3-modules"
