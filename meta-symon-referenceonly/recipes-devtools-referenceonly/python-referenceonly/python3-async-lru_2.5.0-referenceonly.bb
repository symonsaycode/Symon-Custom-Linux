SUMMARY = "Simple cache for asyncio functions"
HOMEPAGE = "https://github.com/aio-libs/async-lru"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=637551ffe345b083f0847cebe17a634d"

SRC_URI[sha256sum] = "5b56919feb734a54b9d7bd1b574628030e0ff3115b168d77b5a53580e486f45a"

PYPI_PACKAGE = "async_lru"

inherit pypi setuptools3

RDEPENDS:${PN} += "python3-modules"
