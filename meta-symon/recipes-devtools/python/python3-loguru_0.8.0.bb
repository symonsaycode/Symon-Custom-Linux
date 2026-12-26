SUMMARY = "Simple logging for Python"
HOMEPAGE = "https://github.com/Delgan/loguru"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=4c50b6bd2e1e6481b0c7ed7691425651"

SRC_URI[sha256sum] = "fb3e4623288e37700a0577f6e0ce776cc1860b5d95c657d67f07a2476b304867"

inherit pypi python_flit_core

RDEPENDS:${PN} += "python3-modules"
