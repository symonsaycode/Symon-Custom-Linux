SUMMARY = "The official Python library for the Anthropic API"
HOMEPAGE = "https://github.com/anthropics/anthropic-sdk-python"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=2453eb85b33e21e22cb4fa811c650d75"

SRC_URI[sha256sum] = "e0cdd336580cb7411c1cdab69f80973e9bf4bff7f8e08141811d46307d45c682"

DEPENDS += "python3-hatch-fancy-pypi-readme-native"

inherit pypi python_hatchling

# pyproject.toml pins hatchling to one exact version.
PEP517_BUILD_OPTS = "--skip-dependency-check"

RDEPENDS:${PN} += " \
    python3-anyio \
    python3-distro \
    python3-docstring-parser \
    python3-httpx \
    python3-jiter \
    python3-modules \
    python3-pydantic \
    python3-sniffio \
    python3-typing-extensions \
"
