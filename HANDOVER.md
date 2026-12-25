# Handover: finish the MSI engine

For Claude Code on the MSI (the Arch build host). Read this and `README.md` first.
Updated 2026-12-25. Delete this file in the last commit before the engine PR is merged.

## Start

```bash
git fetch origin
git switch engine
git submodule update --init --recursive
TEMPLATECONF=$PWD/meta-symon/conf/templates/default source layers/openembedded-core/oe-init-build-env build
```

`main` holds only the LICENSE file. The work is on two branches:

- `yocto-layers`: PR #1, open. All three layers, both machines, images, extensible SDK.
- `engine`: this branch, stacked on `yocto-layers`: NVIDIA driver, CUDA, PyTorch, ExLlamaV3,
  TabbyAPI. Its PR goes against `yocto-layers`.

## Goal

A read-only backend image for `symon-msi` (Ryzen 9 7900X, 32 GB RAM, RTX 5070 Ti 16 GB) that
boots and serves ExLlamaV3 through TabbyAPI. The focus is long context and quantization,
including the KV cache. The reference is `symoneural/symon-long-context-studio`
(`stack.sh`, `fit.py`), which already works on Arch.

## What Garrett decided

- Backend, frontend and MinIO are separate systems. This job is the engine on the MSI only:
  no S3/MinIO model storage and no frontend software. Everything is local, no cloud.
- Layers: `meta-symon-distro` holds what all systems share, `meta-symon-bsp` the machines,
  `meta-symon` the images and software. The engine is spread over all three.
- No package manager in any image. The production root is read-only and nothing changes
  after boot. All compiling happens under bitbake on the build host, never at boot.
- SDKs do not go in images. Use the Yocto extensible SDK.
- Wire up the existing engine forks at their pins; do not change their code.
- X11, not Wayland.
- Pushing to a branch needs no approval. Merging to `main` does.
- Do only what is asked: no extra builds or backups. A question gets an answer; it is not a
  request to change something. "Stop" or "pause" means stop.
- Before adding a new tool, build file or layer, explain it in two plain sentences: what it
  solves, whether it builds, runs or configures, and whether something simpler exists here.
  Garrett got this for all pieces of the engine on 2026-12-24 and has not commented on them.
- Pair technical terms with a plain-language equivalent. Name the file to edit rather than
  handing over a sed command. Give commands one at a time when Garrett is typing them.

Secrets stay out of the repo and out of chat: login password hash, Secure Boot keys, WireGuard
config. `local.conf` names them.

## Careful

- The MSI is both the build host and the target, and it dual-boots Windows. Writing a `.wic`
  image erases the whole disk. Have Garrett name the disk before any write; never the Arch or
  Windows one. On 2026-12-25 the MSI had one disk, `nvme0n1`, with both on it, so Symon needs a
  second one. The image takes 80 GB, 64 of them for `/data` (`SYMON_DATA_SIZE` in `local.conf`).
- `LICENSE_FLAGS_ACCEPTED += "nvidia-driver nvidia-cuda"` in `local.conf` accepts NVIDIA's
  licenses. That is Garrett's to uncomment.
- Secure Boot is in use. An unsigned image will not boot with it on (`UKI_SB_KEY`, `UKI_SB_CERT`).

## State

The engine is complete and compiled, and all three backend images build. Tested on the MSI, each time
with the packaged programs inside the image's own file tree, on the RTX 5070 Ti:

- PyTorch and Triton match plain math (13 checks). `engine.py` passes with a small model
  (`Qwen3-0.6B-exl3@4.0bpw`): a chat, and a code hidden in a prompt of 12,688 tokens, with the
  8-bit and the 6-bit KV cache.
- The backend test image boots in a virtual machine through UEFI, systemd-boot and the read-only root.
  All 13 tests that work without an NVIDIA card pass, including a reboot. The service starts under its
  own user and only stops where it needs the card.
- The research image: `convert.py` turned Qwen2.5-0.5B into a 4-bit model that answers correctly, and
  `llmfit` recognizes the card.

Not tested yet, because it needs the image running on the machine itself: the image's own driver on
the card (the tests above used this PC's driver, 620.85.02; the image has 620.73.04), the four
presets with their real models, Secure Boot and the network card.

## Left to do

1. Garrett fills in the login user and the Secure Boot keys in `build/conf/local.conf`
   (`EXTRA_USERS_PARAMS`, `UKI_SB_KEY`, `UKI_SB_CERT`); then `bitbake symon-image-backend` again.
2. Garrett names the disk. Write `symon-image-backend-test` to it, boot it, copy a preset's model to
   `/data/models`, and run the tests as described in `README.md` under "Testing".
3. Check the presets' real models on the card: does the context fit in 16 GB next to nothing else?
   The numbers come from `symon-long-context-studio`, where a desktop also used the card.
4. Then the same disk gets `symon-image-backend`. That erases `/data` as well, so copy the models again.
5. Decisions for Garrett, below. Delete this file in the last commit before the engine PR is merged.

## Findings that save time

**Building**
- PyTorch takes about 70 minutes on the MSI. Its result is kept in `build/sstate-cache`, so it only
  compiles again when its recipe or something it is built from changes.
- Memory is the limit, not the processor. One PyTorch file, `RowwiseScaledMM.cu`, needs 14 GB by
  itself, and PyTorch wants it for two more variants of the card, one of which was stopped at 17 GB.
  The recipe compiles one variant, before everything else. The 96 files of flash attention need
  4 to 7 GB each, so it compiles two of them at a time. Close memory-hungry programs meanwhile.
- KDE's file search (Baloo) indexes the build folder and used up to 7 GB while a build ran.
- To protect the desktop, give a big build a memory limit:
  `systemd-run --user --scope -p MemoryMax=20G bitbake <recipe>`.
- `bitbake -k` goes on after an error, so one run shows all of them.

**PyTorch**
- CMake only searches the target's files when it compiles for another machine, so PyTorch does
  not see its own `third_party` folder and silently leaves out oneDNN. `OECMAKE_EXTRA_ROOT_PATH`
  in the recipe fixes that. Read the summary in `log.do_compile` after a change.
- Left out: several GPUs, cuDNN, MAGMA, and LAPACK on the processor. ExLlamaV3 only wants LAPACK
  when the card runs out of memory while converting a model.

**llmfit**
- One of its libraries asks for Rust 1.95 and the layers have 1.94.1. The recipe switches on the one
  feature it needs. Remove the patch and the two lines when the layers have 1.95.

**Triton**
- ExLlamaV3 imports it at start. It turns Python into GPU code when a model first runs and keeps
  the result in `/data/tabbyapi/triton`.
- It normally compiles a small C file with `gcc` on the machine. bitbake does that now, so the
  image has no compiler.

**Trying things out without a second machine**
- A virtual machine boots the real disk image: QEMU with `ovmf` (UEFI) and `-snapshot`, then
  `TEST_TARGET = "simpleremote"` as in `README.md`. That is how the boot problem below was found.
  This PC's own SSH server also uses port 22222, so run both in a private network
  (`bwrap --dev-bind / / --unshare-net --tmpfs /etc/ssh`, after `bitbake --kill-server`). Otherwise
  the tests, one of which reboots, talk to the PC itself.
- `bwrap` can also start programs in an image's `rootfs` folder with the card
  (`--overlay-src <rootfs>`, `--dev-bind /dev/nvidia*`, and this PC's own driver libraries).
- Yocto's default initramfs mounts every partition of every disk as writable. The read-only root then
  did not mount. `INITRAMFS_SCRIPTS` in `symon-common.inc` leaves those parts out.

**ExLlamaV3**
- `setup.py` needs a PyTorch that runs on the build host, so a `CMakeLists.txt` next to the recipe
  compiles the extension (6 minutes). After an update, compare it with `setup.py` and
  `exllamav3/util/cuda_flags.py`.
- In the research image 25 of the 36 tools start. The others need libraries without a recipe:
  `datasets` (`sc_measure.py`, `ppl.py`, `mmlu.py`, `qbench.py`, `prequant_test.py` and both
  `model_diff`), `transformers`, `formatron` and `human_eval`.

**TabbyAPI**
- It has no Anthropic `/v1/messages` endpoint.
- Settings come from `config.yml`, then `TABBY_<SECTION>_<FIELD>` variables, which win.

**Yocto**
- meta-python-ai and meta-hf were looked at and left out: they pull in meta-virtualization and
  change shared recipes. Write the few recipes needed in `meta-symon`.
- `SDK_TARGETS` takes images only. Library recipes there break the SDK install.
- `SDK_INCLUDE_PKGDATA` stays off: it means 3,775 recipes, and two do not resolve.
- A read-only image fails to build if any package has a script that must run on the target.
- With a read-only root, `/var/lib` and `/var/cache` are RAM copies. Persistent things go on
  `/data`; services that use it need `RequiresMountsFor=/data`.
- sshd is on port 22222 through a service, not the socket unit.

## Questions for Garrett

- Which toolchain builds the Windows apps: MinGW, Swift for Windows, or Microsoft's SDK?
  "Darwin SDK" is taken to mean Swift 6.4, xtool and `darwin.artifactbundle`. Neither SDK is
  written yet, and neither blocks the engine.
- How models get onto `/data`: `scp` over the network after the first boot, or copied onto the data
  partition from Arch before it. The folder belongs to root.
- Whether the Alienware may use the engine. It only answers on the MSI itself; `README.md` says how
  to open it to the WireGuard address.
- Wi-Fi on the MSI: the card (WCN785x) needs the `ath12k` driver, which the kernel does not switch on.
  The network cable works (RTL8126, `r8169`). Without Wi-Fi the firmware, 1.9 GB of the image's
  5.4 GB, can shrink to the few files the MSI needs. The Alienware's `lspci -nnk` is still missing.
- Whether the research image needs `datasets`. `sc_measure.py`, the first step of making an
  SCP model, does not start without it.
- Whether to merge PR #1.
