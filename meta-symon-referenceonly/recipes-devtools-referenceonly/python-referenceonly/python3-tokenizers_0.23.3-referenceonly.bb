SUMMARY = "Turns text into the numbers a language model reads, and back"
HOMEPAGE = "https://github.com/huggingface/tokenizers"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://tokenizers/LICENSE;md5=86d3f3a95c324c9479bd8986968f4327"

SRC_URI[sha256sum] = "cded33237c77caeef62944d32aa9a7ef42bdce2b3497e18d137e072a8c4be438"

require ${BPN}-crates.inc

inherit pypi cargo-update-recipe-crates python_maturin

CARGO_SRC_DIR = "bindings/python"

RDEPENDS:${PN} += "python3-huggingface-hub python3-modules"
