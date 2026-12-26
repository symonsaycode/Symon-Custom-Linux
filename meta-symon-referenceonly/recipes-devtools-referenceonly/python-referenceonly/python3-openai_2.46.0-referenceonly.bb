SUMMARY = "The official Python library for the OpenAI API"
HOMEPAGE = "https://github.com/openai/openai-python"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=0ea6c924de5bc3823bdb7280ae3096c1"

SRC_URI[sha256sum] = "0421e0735ac41451cad894af4cddf0435bfbf8cbc538ac0e15b3c062f2ddc06a"

DEPENDS += "python3-hatch-fancy-pypi-readme-native"

inherit pypi python_hatchling

# pyproject.toml pins hatchling to one exact version.
PEP517_BUILD_OPTS = "--skip-dependency-check"

RDEPENDS:${PN} += " \
    python3-anyio \
    python3-distro \
    python3-httpx \
    python3-jiter \
    python3-modules \
    python3-pydantic \
    python3-sniffio \
    python3-tqdm \
    python3-typing-extensions \
"
