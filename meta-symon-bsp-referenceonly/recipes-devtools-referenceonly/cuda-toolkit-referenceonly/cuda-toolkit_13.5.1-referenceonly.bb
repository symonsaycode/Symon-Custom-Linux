SUMMARY = "NVIDIA CUDA toolkit: compiler, headers and GPU math libraries"
DESCRIPTION = "NVIDIA's prebuilt CUDA parts, put together in one folder the way \
their own installer does it. The build host compiles with nvcc from that folder; \
images only get the run-time libraries."
HOMEPAGE = "https://developer.nvidia.com/cuda-toolkit"
SECTION = "devel"

# NVIDIA's license has to be accepted in local.conf. The open-source licenses
# are for cccl, the C++ headers (Thrust, CUB, libcu++).
LICENSE = "LicenseRef-Proprietary AND Apache-2.0 WITH LLVM-exception AND Apache-2.0 AND BSD-3-Clause AND BSD-2-Clause AND BSL-1.0 AND (MIT OR NCSA)"
LICENSE_FLAGS = "nvidia-cuda"
LIC_FILES_CHKSUM = "file://cuda_nvcc-linux-x86_64-13.5.79-archive/LICENSE;md5=1a0943a7dbf4b4b0ec9510009d5180eb \
                    file://cccl-linux-x86_64-13.3.5.0.6-archive/LICENSE;md5=ec8653f47592a53a19803d8526d8dadc"

CUDA_REDIST = "https://developer.download.nvidia.com/compute/cuda/redist"
# Name, version and SHA-256 of each part, from redistrib_13.5.1.json in that folder.
CUDA_PARTS = " \
    cuda_nvcc:13.5.79:76d11137cd996c32fbc81e6100625767101d6134a7f0a8d53ed6cbe8cb92b98d \
    cuda_crt:13.5.79:4112b29757a19e88b2a3e580575f067b16e2699d331b4323967ee1951bc7be5c \
    libnvvm:13.5.79:00f710d7596767458b8fb40ed184d7649ec6861e88666cd96288b5daa46ec130 \
    cccl:13.3.5.0.6:5139f641e72df6b0c64ee9e68cabaeafa9a5e36a4b1f7d370a1dc0dac62dd72f \
    cuda_cudart:13.5.76:f1d6e5fa74d91c7c18ebeeb13d0067530ad288b6b173b643167a97b8870a3826 \
    libcublas:13.11.0.59:ac479efa183ae2e7913b4fe13299ad5c093613b525f88e55433d9c7ffda04ed1 \
    libcufft:12.5.0.65:62ae0032784ab7f9288269ad6816952660c1ebd4374191df7286e0d20277efa4 \
    libcurand:10.4.5.76:a0032471a9f3ea7b8c04b29c4666fb0e6c4139198334c5ba15943a86806d15cc \
    libcusolver:12.4.2.4:6d082851398f05b23c79f40eb43135e23e2bc324ccd9751d9880108294af7623 \
    libcusparse:12.9.8.2:fca039044840c759a22aa4b29dc8dcf090d32f626cfc4afdd2454b2d0d43fe9d \
    libnvjitlink:13.5.79:a1e42017fcf530e351613c1a736e0e439685dd0dfb5731e19882cf428640d3f0 \
    cuda_nvrtc:13.5.79:cbca98465aca0b57ff78c9c0020143dea77aa49d948f889a7bc5917470e65613 \
    cuda_cupti:13.5.76:3687e304bc656c7e0217caa3fa4cefd2c7f8ad11cb37132f7419ecbadba56baa \
    cuda_nvtx:13.5.76:83b443f536a90eb4ff5152c0bf2ab4dc29cb181d1566d55b8380d9b4990e38fc \
    cuda_profiler_api:13.5.76:a3f464af85361933d7aabf83eb6852c5c8e5849d999b22ff72b61b50b8e03527 \
    cuda_tileiras:13.5.79:77d8f5ce84e8845d3156238856e890e2aad3f3585ee8be96be0a8409c5633c43 \
    cuda_nvml_dev:13.5.79:a96426198501cf22fb63b84a689cc6cfbd906fb6b869dfcfdab309201bb8c7df \
"
def cuda_archives(d):
    uris = []
    for part in d.getVar('CUDA_PARTS').split():
        name, version, sha256 = part.split(':')
        uris.append('%s/%s/linux-x86_64/%s-linux-x86_64-%s-archive.tar.xz;sha256sum=%s'
                    % (d.getVar('CUDA_REDIST'), name, name, version, sha256))
    return ' '.join(uris)
SRC_URI = "${@cuda_archives(d)}"

S = "${UNPACKDIR}"

COMPATIBLE_HOST = "x86_64.*-linux"

# Everything goes under one folder. cuda.bbclass names it too.
prefix = "/usr/local/cuda-13.5"

do_configure[noexec] = "1"
do_compile[noexec] = "1"

# Left out: static copies of the libraries (2 GB), the stand-ins for BLAS and
# FFTW, the multi-GPU solver and the profiler's hardware counters.
do_install() {
    install -d ${D}${prefix}
    for part in ${S}/*-archive; do
        for dir in bin include lib nvvm/bin nvvm/libdevice; do
            [ -d $part/$dir ] || continue
            tar -C $part -cf - --exclude=stubs --exclude='*_static.a' \
                --exclude='libnvblas.*' --exclude='libcufftw.*' --exclude='libcusolverMg.*' \
                --exclude='libnvperf_*' --exclude='libcheckpoint.*' --exclude='libpcsamplingutil.*' \
                $dir | tar -C ${D}${prefix} --no-same-owner -xf -
        done
    done
    # nvcc links this one into every program unless told otherwise.
    install -m 0644 ${S}/cuda_cudart-*/lib/libcudart_static.a ${D}${libdir}/
    # Placeholders to link against. The real libraries come with the driver.
    install -d ${D}${libdir}/stubs
    install -m 0755 ${S}/cuda_cudart-*/lib/stubs/libcuda.so \
        ${S}/cuda_nvml_dev-*/lib/stubs/libnvidia-ml.so ${D}${libdir}/stubs/
    # nvcc looks for its libraries in lib64.
    ln -s lib ${D}${prefix}/lib64

    install -d ${D}${sysconfdir}/ld.so.conf.d
    echo ${libdir} > ${D}${sysconfdir}/ld.so.conf.d/cuda.conf
}

# Other recipes see the whole folder, compiler included.
SYSROOT_DIRS = "${prefix}"

# NVIDIA's files are used as they are.
INHIBIT_PACKAGE_STRIP = "1"
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INHIBIT_SYSROOT_STRIP = "1"

FILES:${PN} = "${libdir}/lib*.so.* ${sysconfdir}/ld.so.conf.d"
FILES:${PN}-dev += "${bindir} ${prefix}/nvvm ${prefix}/lib64 ${libdir}/stubs"
# The placeholders are real .so files, and must not pass for the driver's libraries.
INSANE_SKIP:${PN}-dev += "dev-elf"
PRIVATE_LIBS:${PN}-dev = "libcuda.so.1 libnvidia-ml.so.1"
