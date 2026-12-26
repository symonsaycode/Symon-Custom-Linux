SUMMARY = "Compiler for GPU kernels written in Python"
DESCRIPTION = "Triton's own prebuilt package, without the parts for AMD cards, \
older NVIDIA cards, profiling and testing. ExLlamaV3 needs it to start."
HOMEPAGE = "https://triton-lang.org/"
SECTION = "devel/python"

# Triton is MIT. NVIDIA's assembler (ptxas) comes with it, under NVIDIA's license.
LICENSE = "MIT AND LicenseRef-Proprietary"
LICENSE_FLAGS = "nvidia-cuda"
LIC_FILES_CHKSUM = "file://triton-${PV}.dist-info/licenses/LICENSE;md5=048160ce07d177648e699b6f41a72b9a"

# A Python wheel is a zip file; the name makes bitbake unpack it.
SRC_URI = "https://files.pythonhosted.org/packages/cp312/t/triton/triton-${PV}-cp312-abi3-manylinux_2_27_x86_64.manylinux_2_28_x86_64.whl;downloadfilename=triton-${PV}.zip;subdir=triton-${PV} \
           file://0001-nvidia-load-the-C-module-that-comes-with-the-package.patch"
SRC_URI[sha256sum] = "5e52ab4e2f1d64f0ac494c9aa723697b793f81a91c4cae4c36608ca0bc4267bf"

S = "${UNPACKDIR}/triton-${PV}"

DEPENDS = "cuda-toolkit"

inherit python3native python3-dir setuptools3-base

COMPATIBLE_HOST = "x86_64.*-linux"

NVIDIA_BACKEND = "triton/backends/nvidia"

do_configure[noexec] = "1"

# The options are the ones Triton uses when it compiles this file itself.
do_compile() {
    ${CC} ${CFLAGS} -O3 -shared -fPIC -Wno-psabi ${LDFLAGS} \
        -I${S}/${NVIDIA_BACKEND}/include -I${STAGING_INCDIR}/${PYTHON_DIR} \
        -o ${B}/cuda_utils.so ${S}/${NVIDIA_BACKEND}/driver.c \
        -L${STAGING_DIR_HOST}/usr/local/cuda-13.5/lib/stubs -lcuda
}

do_install() {
    install -d ${D}${PYTHON_SITEPACKAGES_DIR}
    cp -R --no-dereference --preserve=mode ${S}/triton ${S}/triton-${PV}.dist-info ${D}${PYTHON_SITEPACKAGES_DIR}
    cd ${D}${PYTHON_SITEPACKAGES_DIR}
    install -m 0755 ${B}/cuda_utils.so ${NVIDIA_BACKEND}/

    rm -r triton/backends/amd triton/instrumentation triton/plugins triton/include triton/FileCheck
    sed -i -e '/^amd = /d' triton-${PV}.dist-info/entry_points.txt
    rm -r ${NVIDIA_BACKEND}/include ${NVIDIA_BACKEND}/lib/cupti ${NVIDIA_BACKEND}/lib/cupti-blackwell
    rm ${NVIDIA_BACKEND}/driver.c ${NVIDIA_BACKEND}/bin/ptxas ${NVIDIA_BACKEND}/bin/nvdisasm ${NVIDIA_BACKEND}/bin/cuobjdump
}

# NVIDIA built ptxas with its own options, and without debug symbols.
INSANE_SKIP:${PN} = "already-stripped ldflags"

# The driver package also has the loader path that NVIDIA's ptxas needs.
RDEPENDS:${PN} += "nvidia-driver python3-modules"
