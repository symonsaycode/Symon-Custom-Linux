SUMMARY = "Sends answers to the browser piece by piece (server-sent events)"
HOMEPAGE = "https://github.com/sysid/sse-starlette"
LICENSE = "BSD-3-Clause"
LIC_FILES_CHKSUM = "file://LICENSE;md5=512780230e4edd77125d98c5f52abafe"

SRC_URI[sha256sum] = "9c17694696fc98f91a5bf2b358c9e2d6c9269e44ad452f4f8feb5c124dcc9e38"

PYPI_PACKAGE = "sse_starlette"

inherit pypi python_setuptools_build_meta

RDEPENDS:${PN} += "python3-anyio python3-modules python3-starlette"
