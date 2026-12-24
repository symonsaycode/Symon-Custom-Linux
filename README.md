# symon-custom-linux

Yocto 6.0 ("Wrynose") layers that build the SyMoNeuRaL server OS for the MSI and
the Alienware. The image starts from `core-image-minimal` and has no package
manager on the server.

## Layout

| Path | What it holds |
|---|---|
| `meta-symon-distro` | Distro rules (`symon`: systemd, PAM, polkit) and `packagegroup-symon-base`, Arch's `base` without pacman |
| `meta-symon-bsp` | Machines: `symon-msi` (Ryzen 9 7900X, RTX 5070 Ti) and `symon-alien` (i9-10900KF, Radeon R5 340) |
| `meta-symon` | `symon-server-image`, its package groups, SSH on 22222, xrdp on 28673, build templates |
| `layers/` | Upstream layers, pinned as submodules |

Upstream layers: bitbake 2.18, openembedded-core, meta-yocto and meta-openembedded
(wrynose), meta-qt6 (6.12), meta-kf6 and meta-kde (KDE), meta-intel, and
meta-secure-core (only its signing-key and tpm2 layers are used).

## Build (on the Arch host)

```bash
git clone --recurse-submodules https://github.com/symoneural/symon-custom-linux.git
cd symon-custom-linux
TEMPLATECONF=$PWD/meta-symon/conf/templates/default source layers/openembedded-core/oe-init-build-env build
bitbake symon-server-image                       # MSI
MACHINE=symon-alien bitbake symon-server-image   # Alienware
```

The disk image ends up in `build/tmp/deploy/images/<machine>/` as a `.wic.zst` file.

## Still to write

- SonicDE recipes for the desktop group. meta-kde's Plasma recipes are the starting
  point, and meta-kf6 already ships KDE Frameworks 6.31, the version SonicDE uses.
- NVIDIA open driver, its userspace libraries and `libva-nvidia-driver` for `symon-msi`
  (and `symon-alien` once its NVIDIA card is in).
- Signing systemd-boot for Secure Boot. The UKI is already signed when `UKI_SB_KEY` and
  `UKI_SB_CERT` are set in `build/conf/local.conf`.

## Kept out of this repo

- The WireGuard config, which holds your private key: import it on first boot with
  `nmcli connection import type wireguard file <file>`.
- Secure Boot keys and the login password hash: set them in `build/conf/local.conf`
  (examples are in the template).
