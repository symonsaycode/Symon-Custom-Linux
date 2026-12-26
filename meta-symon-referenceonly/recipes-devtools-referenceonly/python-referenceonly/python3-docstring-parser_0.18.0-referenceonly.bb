SUMMARY = "Parse Python docstrings in reST, Google and Numpydoc format"
HOMEPAGE = "https://github.com/rr-/docstring_parser"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE.md;md5=4014649477385d83f428a6adae447a49"

SRC_URI[sha256sum] = "292510982205c12b1248696f44959db3cdd1740237a968ea1e2e7a900eeb2015"

PYPI_PACKAGE = "docstring_parser"

inherit pypi python_hatchling

RDEPENDS:${PN} += "python3-modules"
