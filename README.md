# symon-custom-linux

Yocto 6.0 ("Wrynose") build of the SyMoNeuRaL systems: the MSI backend (the
ExLlamaV3 long-context engine) and the Alienware frontend (desktop, remote
access and MinIO storage on its own partition). Upstream layers are never edited.

## Layers

| Layer | Holds |
|---|---|
| `meta-symon-distro` | The `symon` distro, shared by every system: systemd, PAM, polkit, sudo for the `wheel` group, SSH on port 22222, and `packagegroup-symon-base` (Arch's `base` without pacman) |
| `meta-symon-bsp` | The two machines: kernel settings, boot chain, CPU microcode, firmware and disk layouts |
| `meta-symon` | Images, package groups, tests and the Symon software |
| `layers/` | Upstream layers, pinned as submodules |

## Machines

| Machine | Hardware | Role | Disk layout |
|---|---|---|---|
| `symon-msi` | Ryzen 9 7900X, RTX 5070 Ti | Backend | boot, root, `/data` (models, keys, caches) |
| `symon-alien` | i9-10900KF, Radeon R5 340 | Frontend | boot, root, `/home`, `/var/lib/minio` |
| `qemux86-64` | Emulated | Testing | Yocto's default |

Both machines boot through UEFI: systemd-boot starts one unified kernel image that
holds the kernel, the initramfs, the kernel command line and the CPU microcode.
With `UKI_SB_KEY` and `UKI_SB_CERT` set, the boot loader and that image are signed
for Secure Boot.

The kernel is Yocto's generic PC kernel plus the fragments in
`meta-symon-bsp/recipes-kernel/linux/files/symon-kmeta`: WireGuard, connection
tracking, zram, newer Wi-Fi and Bluetooth adapters, TPM, Thunderbolt, more
filesystems, the AMD platform drivers on the MSI and the Radeon drivers on the
Alienware. The Wi-Fi list and the firmware (all of `linux-firmware`) are wider
than these two machines need until `lspci -nnk` from both is checked in.

## Images

| Image | Machine | Use |
|---|---|---|
| `symon-image-minimal` | any | Bring-up and smoke tests: base system, network, SSH. Root logs in without a password |
| `symon-image-backend` | `symon-msi` | Production engine. Read-only root filesystem |
| `symon-image-backend-test` | `symon-msi` | The production image plus root login for automated tests |
| `symon-image-backend-dev` | `symon-msi` | Development: writable, compilers, debuggers, profilers, headers, client libraries |
| `symon-image-frontend` | `symon-alien` | Production desktop (X11, xrdp) with the client libraries |
| `symon-image-frontend-test` | `symon-alien` | The production image plus root login for automated tests |
| `symon-image-frontend-dev` | `symon-alien` | Development |

Backend and frontend images refuse to build for the wrong machine. Yocto's own
`core-image-*` images also build and boot on both machines.

On the read-only backend nothing outside `/data` survives a reboot: `/var/lib` and
the other state folders are fresh copies in RAM at every boot. SSH host keys are
kept in `/data/ssh` so the machine keeps its identity.

## Build (on the Arch host)

```bash
git clone --recurse-submodules https://github.com/symoneural/symon-custom-linux.git
cd symon-custom-linux
TEMPLATECONF=$PWD/meta-symon/conf/templates/default source layers/openembedded-core/oe-init-build-env build
```

Edit `build/conf/local.conf` first: it names the login user, and optionally the
Secure Boot keys and a WireGuard config. Then:

```bash
bitbake symon-image-backend                         # MSI (the default machine)
MACHINE=symon-alien bitbake symon-image-frontend    # Alienware
```

Images land in `build/tmp/deploy/images/<machine>/` as `.wic.zst` with a `.wic.bmap`.
Each one is a whole disk: `bmaptool copy <image>.wic.zst /dev/sdX` replaces
everything on that disk, so give Symon a disk of its own and never the Windows one.

## Testing

In QEMU, on the build host:

```bash
MACHINE=qemux86-64 bitbake symon-image-minimal
MACHINE=qemux86-64 bitbake symon-image-minimal -c testimage
```

On a real machine, write the `-test` image to it, boot it, add these three lines to
`build/conf/local.conf`, then run `bitbake symon-image-backend-test -c testimage`:

```
TEST_TARGET = "simpleremote"
TEST_TARGET_IP = "<machine-ip>:22222"
TEST_SERVER_IP = "<build-host-ip>"
```

The tests are Yocto's `ping`, `ssh`, `systemd` and `uki` plus
`meta-symon/lib/oeqa/runtime/cases/symon.py`: read-only root, the `/data`
partition and the persistent SSH host keys.

## SDKs for application development

All SDKs come from a `-dev` image, so they match what is on the device.

| SDK | Runs on | Build |
|---|---|---|
| Standard | Linux | `bitbake symon-image-backend-dev -c populate_sdk` |
| Extensible (`devtool`) | Linux | `bitbake symon-image-backend-dev -c populate_sdk_ext` |
| Windows | Windows | `SDKMACHINE=x86_64-mingw32 bitbake symon-image-backend-dev -c populate_sdk` |
| Darwin | macOS | A separate build directory, see below |

Use `symon-image-frontend-dev` with `MACHINE=symon-alien` for the frontend. The SDKs
land in `build/tmp/deploy/sdk/`. Each one holds a cross-compiler for the target and
the image's headers and libraries, including Python with the OpenAI and Anthropic
client libraries.

The standard SDK installs from a `.sh` file; `source` its `environment-setup-*`
script to get `CC`, `CXX`, `PKG_CONFIG` and the sysroot. The extensible SDK adds:

```bash
devtool modify <recipe>
devtool build <recipe>
devtool deploy-target <recipe> root@<target-ip>
devtool finish <recipe> <path-to>/meta-symon
```

The Darwin SDK needs `meta-darwin`, which patches the compilers, so it gets its own
build directory and shares nothing with the normal one. It also downloads Apple's
macOS SDK, which is covered by the Xcode license.

```bash
TEMPLATECONF=$PWD/meta-symon/conf/templates/sdk-darwin source layers/openembedded-core/oe-init-build-env build-sdk-darwin
bitbake symon-image-backend-dev -c populate_sdk
```

## Still to write

- The backend engine: ExLlamaV3, TabbyAPI and PyTorch with CUDA, with weight and KV cache
  quantization settings, plus the NVIDIA open driver and CUDA for `symon-msi`.
- The MinIO server for the frontend (meta-oe only has the MinIO client).
- SonicDE recipes and Radeon acceleration (mesa `radeonsi`) for the desktop.

## Kept out of this repo

The login password hash, the Secure Boot keys and the WireGuard config (it holds a
private key) are named in `build/conf/local.conf` and read from your own files at
build time. An image built with them contains them, so keep such images private.
