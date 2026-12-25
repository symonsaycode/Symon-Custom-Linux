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
| `symon-image-backend-test` | `symon-msi` | Backend with root login for automated tests, without the named login user |
| `symon-image-backend-dev` | `symon-msi` | For use with the extensible SDK: writable, root login for `devtool deploy-target`, debugger and profiler |
| `symon-image-frontend` | `symon-alien` | Production desktop (X11, xrdp) |
| `symon-image-frontend-test` | `symon-alien` | Frontend with root login for automated tests, without the named login user |
| `symon-image-frontend-dev` | `symon-alien` | For use with the extensible SDK |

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
Secure Boot keys and production WireGuard configs scoped to the production
images. Remove any existing unscoped `SYMON_WIREGUARD_CONF` assignment, since it
still applies to every image. The config filename becomes the tunnel name. Then:

```bash
bitbake symon-image-backend                         # MSI (the default machine)
MACHINE=symon-alien bitbake symon-image-frontend    # Alienware
```

The production and `-dev` recipes enable `extrausers` for `EXTRA_USERS_PARAMS`;
the `-test` and minimal recipes do not. Remove any older global
`IMAGE_CLASSES += "extrausers"` line from `local.conf`, since it also affects
other images, including the initramfs.

Images land in `build/tmp/deploy/images/<machine>/` as `.wic.zst` with a `.wic.bmap`.
Each one is a whole disk: `bmaptool copy <image>.wic.zst /dev/sdX` replaces
everything on that disk, so give Symon a disk of its own and never the Windows one.
Boot with only one disk containing a Symon root filesystem attached: both
layouts and copies of an image use the same `symon-root` label, so another such
disk could be mounted as root.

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

Always set `TEST_TARGET_IP` for `simpleremote`: if omitted, the current default
is `192.168.7.2:22222`, and the tests could connect to or reboot another device.

The tests are Yocto's `ping`, `ssh`, `systemd` and `uki` plus
`meta-symon/lib/oeqa/runtime/cases/symon.py`: read-only root, the `/data`
partition and the persistent SSH host keys.

## Development with the extensible SDK

Images hold only what runs on the machine. Compilers, headers and the libraries
applications are written against come from Yocto's extensible SDK, in two lanes.

Lane 1, the factory, on the Arch host: build a `-dev` image, the SDK that matches
it, and the libraries the SDK offers. In a fresh shell from the checkout root,
initialize a new, separate build directory:

```bash
TEMPLATECONF=$PWD/meta-symon/conf/templates/default source layers/openembedded-core/oe-init-build-env build-dev
```

In `build-dev/conf/local.conf`, set `SSTATE_DIR = "${TOPDIR}/sstate-cache"` and
leave out production credentials, including all scoped and unscoped
`EXTRA_USERS_PARAMS`, Secure Boot keys and production WireGuard configs. Check
other included configuration and environment settings too. Start with an empty
sstate cache; do not reuse the production cache or mirror, including through
`SSTATE_MIRRORS` or `SYMON_SDK_SSTATE`. Build in this separate environment:

```bash
bitbake symon-image-backend-dev
bitbake symon-image-backend-dev -c populate_sdk_ext
bitbake python3-openai python3-anthropic
```

Use `symon-image-frontend-dev` with `MACHINE=symon-alien` for the frontend. The
installer lands in `build-dev/tmp/deploy/sdk/` as a `.sh` file. It is the small kind
(`SDK_EXT_TYPE` in the distro): the cross-compiler, `devtool` and these layers,
with everything else fetched prebuilt from this build's `sstate-cache` folder.
Installed on the build host it finds that folder by its path. For another
machine, serve the folder over HTTPS with a trusted certificate and set
`SYMON_SDK_SSTATE` in `local.conf` before building the SDK. Restrict mirror
access to recipients authorized to receive production credentials: `.siginfo`
files in the shared cache can contain the login password hash, so HTTPS alone
does not protect it from mirror users. Alternatively, publish a separate cache
built without production credentials.

Lane 2, daily development, inside the installed SDK with the `-dev` image running
on the machine:

```bash
devtool sdk-install python3 python3-openai python3-anthropic
devtool add <name> <source>            # or: devtool modify <recipe>
devtool build <recipe>
devtool deploy-target -P 22222 <recipe> root@<target-ip>
devtool finish <recipe> <path-to>/meta-symon
```

`devtool sdk-install` adds a library to the SDK's target sysroot from the prebuilt
results, and with `-s` builds one it cannot find; it does not install packages
on the target. `devtool deploy-target` copies the recipe's files to the target
but does not install its `RDEPENDS`. Add required runtime packages to the
development image before building it, for example in `build-dev/conf/local.conf`:

```
IMAGE_INSTALL:append:pn-symon-image-backend-dev = " <runtime-package>"
```

Use `pn-symon-image-frontend-dev` for the frontend. Rebuild and boot/deploy that
updated development image before using `devtool deploy-target`; packages added
to `IMAGE_INSTALL` bring in their own `RDEPENDS`.

The images for the machines come from lane 1. Do not assume the SDK exporter
removes every credential-bearing setting: scoped `EXTRA_USERS_PARAMS` assignments
can be copied into its configuration.

## Still to write

- The backend engine: ExLlamaV3, TabbyAPI and PyTorch with CUDA, with weight and KV cache
  quantization settings, plus the NVIDIA open driver and CUDA for `symon-msi`.
- The Windows and Darwin SDKs for the extensible SDK.
- The MinIO server for the frontend (meta-oe only has the MinIO client).
- SonicDE recipes and Radeon acceleration (mesa `radeonsi`) for the desktop.

## Kept out of this repo

The login password hash, the Secure Boot keys and the WireGuard configs (which
hold private keys) are named in `build/conf/local.conf` and read from your own
files at build time. An image built with them contains them, so keep such images
private. Keep production WireGuard keys off `-dev` and `-test` images, which
allow passwordless root SSH; use separate credentials for any bench tunnel. An
SDK installer built from a production configuration may carry credentials.
Image and SDK `.testdata.json`
sidecars can contain the login password hash; keep build and deployment artifacts
private too.
