# Handover: finish the Alienware frontend

For Claude Code on the Alienware (`symon-alien-archlinux`). Read this and `README.md` first.
Written 2026-12-24. Delete this file in the last commit before the frontend PR is merged.

## Start

```bash
git fetch origin
git switch frontend
git submodule update --init --recursive
TEMPLATECONF=$PWD/meta-symon/conf/templates/default source layers/openembedded-core/oe-init-build-env build
```

Set `MACHINE = "symon-alien"` in `build/conf/local.conf`; the template defaults to the MSI.

Branches:

- `main`: only the LICENSE file until PR #1 is merged.
- `yocto-layers`: PR #1, the shared base for both machines.
- `engine`: the MSI's work, done by another Claude Code there. Do not push to it.
- `frontend`: this branch, stacked on `yocto-layers`. Open its PR against `yocto-layers`, or
  against `main` once PR #1 is merged.

## Goal

A frontend image for `symon-alien` (i9-10900KF, 96 GB RAM, Radeon R5 340; an NVIDIA card may
come later): the KDE-style desktop Garrett uses now, on X11, reachable over xrdp and SSH, with
MinIO storage on its own partition. The engine runs on the MSI, another local machine, not a
cloud service.

## Who edits what

| Area | Who |
|---|---|
| `symon-alien.conf`, `symon-alien.scc/.cfg`, `symon-frontend.wks.in`, desktop, MinIO, `symon-image-frontend*` | This machine |
| `symon-msi.conf`, `symon-msi.scc/.cfg`, `symon-backend.wks.in`, NVIDIA, CUDA, engine recipes, `symon-image-backend*` | The MSI. Leave alone |
| `meta-symon-distro`, `symon-common.inc`, `symon-pc.scc/.cfg`, `symon-image.bbclass`, `packagegroup-symon.bb`, templates, `layers/` | Shared |

A shared fix goes in its own small commit on `yocto-layers` (or a PR to `main` once PR #1 is
merged). Pull first: the MSI may have fixed the same thing. Then merge it into `frontend`.

## What Garrett decided

- X11, not Wayland. SonicDE, the X11 fork of KDE Plasma, is what he runs on Arch now.
- xrdp on port 28673, SSH on 22222. He connects from Microsoft's Windows App.
- WireGuard, from his router's config file. He means WireGuard, not Wireshark.
- MinIO is on its own partition on this machine (`/var/lib/minio`). No models yet.
- No package manager in any image. All compiling happens on the build host, never at boot.
- SDKs do not go in images. Use the Yocto extensible SDK.
- Everything is local, no cloud.
- Pushing to a branch needs no approval. Merging to `main` does.
- Do only what is asked: no extra builds or backups. When he asks a question, answer it; it
  is not a request to change something. When he says stop or pause, stop.
- Before adding a new tool, build file or layer, explain it in two plain sentences: what it
  solves, whether it builds, runs or configures, and whether something simpler exists here.
- Pair technical terms with a plain-language equivalent. Name the file to edit rather than
  handing him a sed command. Give commands one at a time when he is typing them.

- Passwords, Secure Boot keys, WireGuard configs and MinIO credentials never go in `local.conf`,
  in the repo or in chat. How they get onto a machine is not decided: ask, do not invent a way.
- Images stay small. Do not worry about disks or disk space; Garrett does a lot of testing in
  QEMU himself before anything is written to a disk.
- This machine is the face of the engine: people use the engine on the MSI through it.

## Careful

- Do not write an image to any disk and do not plan for one. Garrett starts that step himself.
- Production images have no login yet. Test with `symon-image-frontend-test`.

## State

Nothing in this repo has been compiled by bitbake or booted yet. Checks so far were dependency
graphs (`bitbake -g`), which pass for all the frontend images, and individual tools; the PR #1
description lists them.

The frontend image has the X server, xrdp, konsole, audio, Bluetooth, network and storage
tools. It has **no desktop shell, no window manager and no login screen** yet, so it is not
usable as a desktop.

## Do next

1. Prove the base first: `bitbake symon-image-minimal`, then `symon-image-frontend`. Expect
   ordinary first-build failures. Most will be shared fixes, see above.
2. **Desktop.** Upstream `meta-kde` has Plasma 6.7.5 (`plasma-desktop`, `kwin`) but no X11
   window manager recipe was found in it. Arch's `sonic-*` packages and the `sonicde` GitHub
   organization are the sources for SonicDE. Work out the smallest set of packages for an X11
   session and show Garrett the list before writing recipes.
3. **Login screen and xrdp session.** Arch here uses SDDM; the MSI uses SonicDE's own.
   Make xrdp start the same X11 session.
4. **Radeon.** The kernel has `radeon` and `amdgpu`, and the image has firmware and X drivers.
   Mesa still needs the AMD driver (`amd` and `gallium-llvm` in its `PACKAGECONFIG`) for
   graphics acceleration. Use `lspci -nnk` to see which kernel driver the card uses.
5. **MinIO server.** meta-oe's `minio` recipe is only the client. Write the server recipe and a
   systemd service with `RequiresMountsFor=/var/lib/minio`. Add its port to
   `SYMON_LISTEN_PORTS` in the frontend image, and limit access to the MSI and the local
   network. How the credentials get onto the machine is not decided; ask.
6. **Hardware list.** Run `lspci -nnk` and `lsusb` here and narrow the Wi-Fi drivers and firmware.
7. Runtime tests in `meta-symon/lib/oeqa/runtime/cases/`: X session, xrdp port, MinIO answering.

## Findings that save time

- `MACHINE_EXTRA_RDEPENDS` reaches images only through `packagegroup-machine-base`.
- sshd is a service, not the socket unit, because the socket ignores `Port`.
- `DISTRO_FEATURES` must keep `x11`. Check what KDE recipes require before adding features;
  a distro feature is a shared change and also affects the MSI.
- pipewire is built without ffmpeg, which needs a license flag. KDE recipes that need ffmpeg
  (`kpipewire`, `ffmpegthumbs`, `kfilemetadata`) do not resolve until it is accepted in
  `local.conf`. That is Garrett's to accept.
- The desktop needs Qt and KDE compiled from source: expect hours, and tens of GB of disk.
- `SDK_TARGETS` takes images only. Library recipes there break the SDK install.
