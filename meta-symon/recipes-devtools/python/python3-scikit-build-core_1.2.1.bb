# PyTorch needs 1.2 or newer; meta-python has 0.12.2. This is meta-python's
# recipe with its two patches moved to the new version.
SUMMARY = "Build backend for CMake based projects"
HOMEPAGE = "https://github.com/scikit-build/scikit-build-core"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=3b4e748e5f102e31c9390dcd6fa66f09"

PYPI_PACKAGE = "scikit_build_core"
UPSTREAM_CHECK_PYPI_PACKAGE = "${PYPI_PACKAGE}"

DEPENDS = "python3-hatch-vcs-native"

inherit pypi python_hatchling

SRC_URI += " \
    file://0001-builder.py-Check-PYTHON_INCLUDE_DIR.patch \
    file://0001-Find-cmake-from-PATH-instead-of-CMAKE_BIN_DIR.patch \
"
SRC_URI[sha256sum] = "551b512ec95dcaf83d9b7cbdbf75f3c48a32f957a0c276a278acbe026c1639d3"

# Example projects, only for the command that starts a new one. Their folders are
# named "${module}", which bitbake takes for a variable of its own.
do_install:append() {
    rm -r ${D}${PYTHON_SITEPACKAGES_DIR}/scikit_build_core/resources/templates
}

RDEPENDS:${PN} = "python3-packaging python3-pathspec"

BBCLASSEXTEND = "native nativesdk"
