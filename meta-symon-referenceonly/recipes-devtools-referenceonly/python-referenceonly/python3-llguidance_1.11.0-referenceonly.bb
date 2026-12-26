SUMMARY = "Makes a language model answer in a given format, such as JSON"
HOMEPAGE = "https://github.com/guidance-ai/llguidance"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=d4a904ca135bb7bc912156fee12726f0"

SRC_URI[sha256sum] = "19cf5cdc148b1066f1ef805079b8f14d385d63bcab4cc00a5ed9ab0a029d9d47"

require ${BPN}-crates.inc

inherit pypi cargo-update-recipe-crates python_maturin

RDEPENDS:${PN} += "python3-modules"
