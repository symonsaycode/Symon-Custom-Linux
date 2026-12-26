# Compiles CUDA code with NVIDIA's compiler (nvcc) from the cuda-toolkit recipe.
# nvcc runs on the build host, out of the target's own library folder.

# The GPU to compile for: 12.0 is the RTX 50 series. nvcc calls it sm_120.
CUDA_ARCH ?= "12.0"

DEPENDS += "cuda-toolkit"

# The same folder as in the cuda-toolkit recipe.
export CUDA_HOME = "${STAGING_DIR_HOST}/usr/local/cuda-13.5"

# PyTorch, and extensions built against it, read the GPU from here.
export TORCH_CUDA_ARCH_LIST = "${CUDA_ARCH}"

# nvcc leaves the C++ half of each file to Yocto's compiler. It wants that
# compiler's name on its own, and each of its options marked. CMake removes
# "-Werror=..." from this list, so an option and its mark must be one word.
CUDA_HOST_COMPILER = "${@d.getVar('CXX').split()[0]}"
CUDA_HOST_OPTIONS = "${@' '.join('-Xcompiler=' + o for o in d.expand('${CXX} ${DEBUG_PREFIX_MAP}').split()[1:])}"

# CMake links CUDA programs without the options in CXX, which name the target's
# library folder. The linker also has to find libraries that libraries need.
LDFLAGS:prepend = "${TOOLCHAIN_OPTIONS} "
LDFLAGS:append = " -Wl,-rpath-link,${CUDA_HOME}/lib"

# The CUDA_TOOLKIT folders are for PyTorch: when cross-compiling, it only knows
# the second one for Arm.
cmake_do_generate_toolchain_file:append() {
    cat >> ${WORKDIR}/toolchain.cmake <<EOT

set( CMAKE_CUDA_COMPILER ${CUDA_HOME}/bin/nvcc )
set( CMAKE_CUDA_HOST_COMPILER ${CUDA_HOST_COMPILER} )
set( CMAKE_CUDA_FLAGS "${CUDA_HOST_OPTIONS}" CACHE STRING "CUDAFLAGS" )
list(APPEND CMAKE_CUDA_IMPLICIT_INCLUDE_DIRECTORIES ${includedir})
set( CUDAToolkit_ROOT ${CUDA_HOME} )
set( CUDA_TOOLKIT_ROOT_DIR ${CUDA_HOME} )
set( CUDA_TOOLKIT_TARGET_DIR ${CUDA_HOME} )
EOT
}
