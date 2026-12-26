# Compiles ExLlamaV3's C++ and CUDA extension. Its own setup.py needs a PyTorch
# that runs on the build host; this only needs PyTorch's headers and libraries.
# The files and options are the ones from setup.py and exllamav3/util/cuda_flags.py.
cmake_minimum_required(VERSION 3.27)
project(exllamav3_ext LANGUAGES CXX)
set(CMAKE_CXX_STANDARD 20)

find_package(Python REQUIRED COMPONENTS Interpreter Development.Module)
# This also turns on CUDA, for the cards in TORCH_CUDA_ARCH_LIST.
find_package(Torch REQUIRED)
find_library(TORCH_PYTHON torch_python REQUIRED PATHS ${TORCH_INSTALL_PREFIX}/lib)

file(GLOB_RECURSE SOURCES ${EXT_DIR}/*.c ${EXT_DIR}/*.cpp ${EXT_DIR}/*.cu)
list(FILTER SOURCES EXCLUDE REGEX "/rocm/")
Python_add_library(exllamav3_ext MODULE ${SOURCES})

target_compile_definitions(exllamav3_ext PRIVATE
    TORCH_EXTENSION_NAME=exllamav3_ext TORCH_API_INCLUDE_EXTENSION_H
    $<$<COMPILE_LANGUAGE:CXX>:NDEBUG>
    $<$<COMPILE_LANGUAGE:CUDA>:__CUDA_NO_HALF_OPERATORS__>
    $<$<COMPILE_LANGUAGE:CUDA>:__CUDA_NO_HALF_CONVERSIONS__>
    $<$<COMPILE_LANGUAGE:CUDA>:__CUDA_NO_BFLOAT16_CONVERSIONS__>
    $<$<COMPILE_LANGUAGE:CUDA>:__CUDA_NO_HALF2_OPERATORS__>)
target_compile_options(exllamav3_ext PRIVATE
    $<$<COMPILE_LANGUAGE:CXX>:-Ofast>
    "$<$<COMPILE_LANGUAGE:CUDA>:-O3;--use_fast_math;--compress-mode=size>"
    "$<$<COMPILE_LANGUAGE:CUDA>:SHELL:-Xcudafe --diag_suppress=177>"
    "$<$<COMPILE_LANGUAGE:CUDA>:SHELL:-Xcudafe --diag_suppress=20012>")
target_link_libraries(exllamav3_ext PRIVATE
    ${TORCH_LIBRARIES} ${TORCH_PYTHON} CUDA::cublas CUDA::cublasLt)

install(TARGETS exllamav3_ext DESTINATION ${PYTHON_SITEPACKAGES_DIR})
