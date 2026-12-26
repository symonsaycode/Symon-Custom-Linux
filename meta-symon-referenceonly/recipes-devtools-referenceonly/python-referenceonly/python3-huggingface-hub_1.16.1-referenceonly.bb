SUMMARY = "Client for the Hugging Face model hub"
HOMEPAGE = "https://github.com/huggingface/huggingface_hub"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=86d3f3a95c324c9479bd8986968f4327"

# 1.16.4 is the same code, but asks for an older typer than the layers have. With
# the typer from the layers the library works, but not the "hf" command.
SRC_URI[sha256sum] = "7f1dc4c5ec21aed69be630ad0c3378616be16f3de1a47b141c0e812965d9c832"

PYPI_PACKAGE = "huggingface_hub"

inherit pypi setuptools3

# hf-xet is left out: it only speeds up downloads, which work without it.
RDEPENDS:${PN} += " \
    python3-filelock \
    python3-fsspec \
    python3-httpx \
    python3-modules \
    python3-packaging \
    python3-pyyaml \
    python3-tqdm \
    python3-typer \
    python3-typing-extensions \
"
