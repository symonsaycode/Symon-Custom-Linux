SUMMARY = "Safe and fast file format for model weights"
HOMEPAGE = "https://github.com/huggingface/safetensors"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=86d3f3a95c324c9479bd8986968f4327"

SRC_URI[sha256sum] = "fabaf3e0f18a6618d9b36560682562157f77c2b71fcffc7b432be2baed9d753d"

require ${BPN}-crates.inc

inherit pypi cargo-update-recipe-crates python_maturin

CARGO_SRC_DIR = "bindings/python"

RDEPENDS:${PN} += "python3-modules"
