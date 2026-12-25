SUMMARY = "Runs quantized language models on NVIDIA cards"
DESCRIPTION = "ExLlamaV3 from Symoneural's fork: loads EXL3 models and writes \
answers, with the conversation kept in compressed form (quantized KV cache)."
HOMEPAGE = "https://github.com/turboderp-org/exllamav3"

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=b1f3c5910ffd1e4e3a9e62fb681e348d \
                    file://exllamav3/vendor/fla/LICENSE;md5=4c0444bcaa9d8697ab2f03d00db55dbd"

SRC_URI = "git://github.com/symoneural/symon-exllamav3.git;protocol=https;branch=master \
           file://CMakeLists.txt"
SRCREV = "4a6d9e2255f475bad2dee41a3e07c7e6783f3733"

DEPENDS = "python3-torch"

inherit cmake cuda python_setuptools_build_meta

# CMake compiles the extension; setup.py then only packs the Python files.
OECMAKE_SOURCEPATH = "${UNPACKDIR}"
EXTRA_OECMAKE = "-DEXT_DIR=${S}/exllamav3/exllamav3_ext \
                 -DPYTHON_SITEPACKAGES_DIR=${PYTHON_SITEPACKAGES_DIR} \
                 -DTorch_DIR=${STAGING_DIR_HOST}${PYTHON_SITEPACKAGES_DIR}/torch/share/cmake/Torch"
export EXLLAMA_NOCOMPILE = "1"
# It asks for the Python package of ninja, which only setup.py's own compiling uses.
PEP517_BUILD_OPTS = "--skip-dependency-check"

# The CUDA files need a lot of memory each to compile, like PyTorch's.
PARALLEL_MAKE = "-j 10"

do_configure() {
    cmake_do_configure
}

do_compile() {
    cmake_do_compile
    python_pep517_do_compile
}

do_install() {
    cmake_do_install
    python_pep517_do_install
    # The source code of the extension, only of use to compile it again.
    rm -r ${D}${PYTHON_SITEPACKAGES_DIR}/exllamav3/exllamav3_ext

    install -d ${D}${datadir}/exllamav3
    cp -R --no-preserve=ownership ${S}/convert.py ${S}/sc_*.py ${S}/eval ${S}/util \
        ${D}${datadir}/exllamav3
}

# Programs for converting, optimizing and testing models. Some of the tests do not
# start: datasets, transformers, formatron and human_eval have no recipe.
PACKAGES =+ "${PN}-tools"
FILES:${PN}-tools = "${datadir}/exllamav3"
RDEPENDS:${PN}-tools = "${PN} python3-requests python3-tabulate"

RDEPENDS:${PN} += " \
    python3-llguidance python3-marisa-trie python3-modules python3-numpy \
    python3-pillow python3-psutil python3-pydantic python3-pyyaml python3-rich \
    python3-safetensors python3-tokenizers python3-torch \
    python3-triton python3-typing-extensions python3-zstandard \
"
