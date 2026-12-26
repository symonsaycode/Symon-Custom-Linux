SUMMARY = "PyTorch: tensors and neural networks on the GPU"
DESCRIPTION = "PyTorch from Symoneural's fork, compiled for CUDA. It only holds \
what running a language model on one NVIDIA GPU needs."
HOMEPAGE = "https://pytorch.org/"

# PyTorch is BSD-3-Clause. The others are for the projects in third_party that
# become part of its libraries.
LICENSE = "BSD-3-Clause AND Apache-2.0 AND BSD-2-Clause AND BSL-1.0 AND MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=b762eec118abf537112d12521c7965fd"

SRC_URI = "gitsm://github.com/symoneural/symon-pytorch.git;protocol=https;branch=main"
SRCREV = "604be6d908126b5b9c8753d3508de61a043e5f82"
# Only fetch the pinned commits. The complete histories are many gigabytes.
BB_GIT_SHALLOW = "1"

DEPENDS = "python3-numpy python3-packaging-native python3-pyyaml-native \
           python3-scikit-build-core-native python3-typing-extensions-native"

inherit cmake cuda python_pep517

COMPATIBLE_HOST = "x86_64.*-linux"

# Left out: GPUs of other makers, several GPUs or computers working together
# (USE_DISTRIBUTED), NVIDIA libraries that language models do not use, Intel's
# profiler (ITT) and support for several processor sockets (NUMA).
EXTRA_OECMAKE = " \
    -DUSE_ROCM=OFF -DUSE_XPU=OFF \
    -DUSE_DISTRIBUTED=OFF \
    -DUSE_CUDNN=OFF -DUSE_CUDSS=OFF -DUSE_CUFILE=OFF -DUSE_CUSPARSELT=OFF -DUSE_MAGMA=OFF \
    -DUSE_ITT=OFF -DUSE_NUMA=OFF \
    -DBUILD_TEST=OFF \
    -DFLASH_ATTENTION_MAX_JOBS=2 \
    -DPython_NumPy_INCLUDE_DIR=${STAGING_DIR_HOST}${PYTHON_SITEPACKAGES_DIR}/numpy/_core/include \
    -DCAFFE2_CUSTOM_PROTOC_EXECUTABLE=${HOST_TOOLS}/protobuf/protoc \
    -DNATIVE_BUILD_DIR=${HOST_TOOLS} \
"
# PyTorch's own Python build tool runs CMake, with the settings above.
PEP517_BUILD_OPTS = "--skip-dependency-check -Cbuild-dir=${B} \
                     -Ccmake.toolchain-file=${WORKDIR}/toolchain.cmake \
                     -Ccmake.args='${@';'.join(d.getVar('EXTRA_OECMAKE').split())}'"

# PyTorch looks for the projects in third_party with CMake's search commands,
# which otherwise only see the target's files.
OECMAKE_EXTRA_ROOT_PATH = "${S}"

# The MSI has 32 GB of memory. The files of flash attention need up to 7 GB each
# to compile (FLASH_ATTENTION_MAX_JOBS above), and some others up to 4 GB.
PARALLEL_MAKE = "-j 8"

# Debug information would make the libraries many gigabytes larger.
DEBUG_LEVELFLAG = ""
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"

# The build runs a few programs of its own, so those are for the build host.
HOST_TOOLS = "${WORKDIR}/host-tools"
do_configure() {
    mkdir -p ${HOST_TOOLS}/bin
    for tool in mkalias mkdisp mkrename; do
        ${BUILD_CC} ${BUILD_CFLAGS} ${BUILD_LDFLAGS} -o ${HOST_TOOLS}/bin/$tool \
            ${S}/third_party/sleef/src/libm/$tool.c
    done
    cmake ${OECMAKE_GENERATOR_ARGS} -DCMAKE_TOOLCHAIN_FILE=${WORKDIR}/toolchain-native.cmake \
        -DCMAKE_BUILD_TYPE=Release -DCMAKE_POLICY_VERSION_MINIMUM=3.5 -Dprotobuf_BUILD_TESTS=OFF \
        -S ${S}/third_party/protobuf/cmake -B ${HOST_TOOLS}/protobuf
    cmake --build ${HOST_TOOLS}/protobuf --target protoc ${PARALLEL_MAKE}
}

# PyTorch wants this file (matrices of 8-bit floating point numbers) for three
# variants of the RTX 50 series, and one of the special two needs more than 17 GB
# of memory. The line for CMake leaves the one that all other files are compiled
# for. That still takes 14 GB, so the first call builds only this file, with
# nothing next to it. The wheel from that call is not used.
LARGEST_FILE = "aten/src/ATen/native/cuda/RowwiseScaledMM.cu"
EXTRA_OECMAKE += "-DCMAKE_PROJECT_TOP_LEVEL_INCLUDES=${WORKDIR}/largest-file.cmake"
do_compile() {
    echo 'cmake_language(DEFER CALL set_source_files_properties ${S}/${LARGEST_FILE} DIRECTORY caffe2 PROPERTIES COMPILE_FLAGS "")' \
        > ${WORKDIR}/largest-file.cmake
    pyproject-build --no-isolation --wheel --outdir ${WORKDIR}/unused ${S} ${PEP517_BUILD_OPTS} \
        -Cinstall.components=none \
        -Cbuild.targets=caffe2/CMakeFiles/torch_cuda.dir/__/${LARGEST_FILE}.o
    python_pep517_do_compile
}

# Headers and CMake files, for recipes that build PyTorch extensions.
FILES:${PN}-dev += "${PYTHON_SITEPACKAGES_DIR}/torch/include ${PYTHON_SITEPACKAGES_DIR}/torch/share"

# The driver package has libcuda, the library that talks to the card.
RDEPENDS:${PN} += "nvidia-driver python3-filelock python3-fsspec python3-jinja2 \
                   python3-modules python3-networkx python3-numpy python3-setuptools \
                   python3-sympy python3-typing-extensions"

# PyTorch notes down the compiler options it was built with, folders included.
INSANE_SKIP:${PN} = "buildpaths"
INSANE_SKIP:${PN}-dev = "buildpaths"
