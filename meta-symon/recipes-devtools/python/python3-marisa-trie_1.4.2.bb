SUMMARY = "Compact storage for large sets of strings"
HOMEPAGE = "https://github.com/pytries/marisa-trie"
# The second license is for the C++ library inside.
LICENSE = "MIT AND (BSD-2-Clause OR LGPL-2.1-or-later)"
LIC_FILES_CHKSUM = "file://LICENSE;md5=3a7129756b49d24acad0a6ca6bcca0f4 \
                    file://marisa-trie/COPYING.md;md5=e759fcb612bd54a9ec6984d95014742b"

SRC_URI[sha256sum] = "036bea00b28251e9842d91c3cd1a065038b3cd2c499a65c4201c454388d2eb5f"

PYPI_PACKAGE = "marisa_trie"

inherit pypi python_setuptools_build_meta cython

RDEPENDS:${PN} += "python3-modules"
