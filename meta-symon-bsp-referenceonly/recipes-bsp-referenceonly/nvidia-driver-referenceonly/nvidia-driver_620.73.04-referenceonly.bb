SUMMARY = "NVIDIA driver for CUDA: open kernel modules, driver libraries and firmware"
DESCRIPTION = "NVIDIA's open kernel modules built for this kernel, with the CUDA \
driver library, nvidia-smi and the GPU firmware from the same release. Compute \
only: no display modules and no OpenGL."
HOMEPAGE = "https://www.nvidia.com/en-us/drivers/"
SECTION = "kernel"

# The kernel modules are MIT or GPL-2.0; the libraries, tools and firmware are
# under NVIDIA's license, which has to be accepted in local.conf.
LICENSE = "MIT AND LicenseRef-Proprietary"
LICENSE_FLAGS = "nvidia-driver"
LIC_FILES_CHKSUM = "file://LICENSE;md5=92aa2e2af6aa0bcba1c3fe49da021937 \
                    file://kernel-open/nvidia/nv.c;endline=22;md5=fec14eec4c8f5a6fc03357f6bce10104"

NVIDIA_RUN = "NVIDIA-Linux-x86_64-${PV}.run"
SRC_URI = "https://us.download.nvidia.com/XFree86/Linux-x86_64/${PV}/${NVIDIA_RUN} \
           file://60-nvidia.rules"
SRC_URI[sha256sum] = "b5f2e2d5da8435b32539304015b89bf7eb22fe0aec8cd6905b7a6e8a9f9b8f1b"

S = "${UNPACKDIR}/${BP}"
B = "${S}/kernel-open"

inherit module

# module.bbclass leaves out the C library, as kernel modules do not use it. The
# driver's own libraries and programs do, and packaging has to find it for them.
DEPENDS += "virtual/compilerlibs virtual/libc"

COMPATIBLE_HOST = "x86_64.*-linux"

# The installer is a shell script with a zstd tarball after it.
do_unpack[postfuncs] =+ "nvidia_extract"
nvidia_extract() {
    skip=$(sed -n '1,20s/^skip=//p' ${UNPACKDIR}/${NVIDIA_RUN})
    mkdir -p ${S}
    tail -n +$skip ${UNPACKDIR}/${NVIDIA_RUN} | zstd -d | tar -x --no-same-owner -C ${S}
}

# nvidia-modeset, nvidia-drm and nvidia-peermem are for displays and InfiniBand.
NVIDIA_MODULES ?= "nvidia nvidia-uvm"
# RTX 30, 40 and 50 series; the tu10x files are for the GTX 16 and RTX 20 series.
NVIDIA_FIRMWARE ?= "gsp_ga10x.bin ucodes_ga10x.bin"

# NVIDIA's Makefile wants the machine name for ARCH, not the kernel's "x86".
EXTRA_OEMAKE += "ARCH=x86_64 SYSSRC=${STAGING_KERNEL_DIR} SYSOUT=${STAGING_KERNEL_BUILDDIR} \
                 NV_KERNEL_MODULES='${NVIDIA_MODULES}'"
MAKE_TARGETS = "modules"

do_install:append() {
    install -d ${D}${libdir} ${D}${bindir}
    for lib in libcuda.so.1 libnvidia-ml.so.1 libnvidia-ptxjitcompiler.so.1 libnvidia-nvvm.so.4 libnvidia-tileiras.so.1; do
        real=$(echo $lib | sed 's/\.so\..*/.so.${PV}/')
        install -m 0755 ${S}/$real ${D}${libdir}/$real
        ln -s $real ${D}${libdir}/$lib
    done
    install -m 0755 ${S}/libnvidia-nvvm70.so.4 ${D}${libdir}/
    install -m 0755 ${S}/nvidia-smi ${D}${bindir}/
    # libcuda runs this by its full path to load modules and create /dev nodes.
    install -m 4755 ${S}/nvidia-modprobe ${D}${bindir}/
    # Both programs start through the standard x86-64 loader path, /lib64, which
    # Yocto does not have. Without it they fail with "No such file or directory".
    ln -rs ${D}${base_libdir} ${D}/lib64

    install -d ${D}${nonarch_base_libdir}/firmware/nvidia/${PV}
    for fw in ${NVIDIA_FIRMWARE}; do
        install -m 0644 ${S}/firmware/$fw ${D}${nonarch_base_libdir}/firmware/nvidia/${PV}/
    done

    install -D -m 0644 ${UNPACKDIR}/60-nvidia.rules ${D}${nonarch_base_libdir}/udev/rules.d/60-nvidia.rules
}

PACKAGES =+ "${PN}-firmware"
FILES:${PN} = "${libdir}/lib*.so.* ${bindir} ${nonarch_base_libdir}/udev /lib64"
FILES:${PN}-firmware = "${nonarch_base_libdir}/firmware"
RDEPENDS:${PN} += "${PN}-firmware kmod"

# Prebuilt by NVIDIA: already stripped, and libnvidia-nvvm70 has no GNU hash table.
INHIBIT_PACKAGE_STRIP = "1"
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INHIBIT_SYSROOT_STRIP = "1"
INSANE_SKIP:${PN} = "ldflags"
# This runs on the GPU's own processor, which is not x86.
INSANE_SKIP:${PN}-firmware = "arch"
