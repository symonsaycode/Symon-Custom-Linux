# Handover: finish the MSI engine

For Claude Code on the MSI (the Arch build host). Read this and `README.md` first.
Written 2026-12-24. Delete this file in the last commit before the engine PR is merged.

## Start

```bash
git fetch origin
git switch engine
git submodule update --init --recursive
TEMPLATECONF=$PWD/meta-symon/conf/templates/default source layers/openembedded-core/oe-init-build-env build
```

`main` holds only the LICENSE file. The work is on two branches:

- `yocto-layers`: PR #1, open. All three layers, both machines, images, extensible SDK.
- `engine`: this branch, stacked on `yocto-layers`. The NVIDIA driver recipe is started; the
  rest of the engine is not written. No PR yet; open it against `yocto-layers`.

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
- Do only what is asked: no extra builds or backups. When he asks a question, answer it; it
  is not a request to change something. When he says stop or pause, stop.
- Before adding a new tool, build file or layer, explain it in two plain sentences: what it
  solves, whether it builds, runs or configures, and whether something simpler exists here.
  He got this for the ten pieces below on 2026-12-24 and has not commented on them.
- Pair technical terms with a plain-language equivalent. Name the file to edit rather than
  handing him a sed command. Give commands one at a time when he is typing them.

Secrets stay out of the repo and out of chat: login password hash, Secure Boot keys, WireGuard
config. `local.conf` names them.

## Careful

- The MSI is both the build host and the target, and it dual-boots Windows. Writing a `.wic`
  image erases the whole disk. Have Garrett name the disk before any write; never the Arch or
  Windows one.
- `LICENSE_FLAGS_ACCEPTED += "nvidia-driver nvidia-cuda"` in `local.conf` accepts NVIDIA's
  licenses. That is his to uncomment.
- Secure Boot is in use. An unsigned image will not boot with it on (`UKI_SB_KEY`, `UKI_SB_CERT`).

## State

Nothing in this repo has been compiled by bitbake or booted yet. The sandbox it was written
in could not. Checks so far were dependency graphs (`bitbake -g`) and individual tools;
the PR #1 description lists them.

Done on `engine`, unproven:

| File | What |
|---|---|
| `meta-symon-bsp/recipes-bsp/nvidia-driver/` | Open kernel modules, `libcuda`, `nvidia-smi`, firmware (620.73.04), udev rule for the `/dev` nodes |
| `meta-symon-bsp/conf/machine/symon-msi.conf` | Recommends `nvidia-driver` |
| `meta-symon/conf/templates/default/local.conf.sample` | License acceptance line, commented out |

- Tested: `nvidia.ko` and `nvidia-uvm.ko` compiled against Linux 6.18.59 with the MSI kernel
  config, using Ubuntu's GCC 13 and a hand-made `Module.symvers`. The install step was run by
  hand on the real files, before the recipe ever went through bitbake.
- Not tested: `bitbake -g` on the recipe (stopped before a result), a bitbake build, the udev
  rule, loading the modules on the card.
- The driver is only a recommendation, so an image without the license accepted should build
  without it. That is also unchecked. The engine package should require it.

## Do next

1. Prove the base first: `bitbake symon-image-minimal`, then `symon-image-backend`. Expect
   ordinary first-build failures and fix them on `yocto-layers`, then bring them into `engine`.
2. `bitbake nvidia-driver` with the licenses accepted.
3. **`cuda-toolkit` 13.5.1** (`meta-symon-bsp`), prebuilt. Table below.
4. **`cuda.bbclass`** (`meta-symon-bsp`): where CUDA is, target `12.0` (`sm_120`). meta-tegra's
   `classes-recipe/cuda.bbclass` (wrynose) is a good model.
5. **`python3-scikit-build-core` 1.2.1** (the layers have 0.12.2; PyTorch wants >= 1.2). Rebase
   meta-python's two patches.
6. **`python3-torch`** from `symoneural/symon-pytorch` at
   `604be6d908126b5b9c8753d3508de61a043e5f82` (2.17.0a0).
7. **`python3-triton` 3.9.0**, prebuilt wheel.
8. **Python libraries** missing from the layers: tokenizers (< 1), safetensors,
   huggingface-hub, loguru, sse-starlette, async-lru, uvloop, marisa-trie, llguidance
   (>= 1.7.0). `fastapi-slim` is missing too, but `python3-fastapi` 0.135.3 is there. The
   other direct requirements exist.
9. **`python3-exllamav3`** from `symoneural/symon-exllamav3` at `4a6d9e2255f4` (1.7.5).
10. **`symon-tabbyapi`** from `symoneural/symon-tabbyAPI` at `29d9c46a5b7d`: service, presets,
    port 5000. Add 5000 to `SYMON_LISTEN_PORTS` in the backend image if it listens beyond
    loopback.
11. **llmfit** (`symoneural/symon-llmfit` at `9b1294ddf7cd`) and a research image with
    ExLlamaV3's conversion and evaluation tools. Not for production.
12. Runtime tests in `meta-symon/lib/oeqa/runtime/cases/`: `nvidia-smi`, a PyTorch GPU
    operation, a chat, and the long-prompt test from `stack.sh`.

## Engine presets (from `stack.sh`)

| Preset | Model | Context | KV cache bits | Draft |
|---|---|---|---|---|
| smart (default) | `turboderp/Qwen3.8-27B-exl3@SCP_3.00bpw` | 65536 | 8 | mtp |
| long | `turboderp/Qwen3.5-9B-exl3@6.00bpw` | 262144 | 8 | ngram |
| sharp | `turboderp/Qwen3.8-27B-exl3@SCP_4.00bpw` | 24576 | 6 | mtp |
| small | `turboderp/Qwen3-8B-exl3@4.0bpw` | 32768 | 8 | ngram |

The full `main.py` command line is in `stack_start` in `stack.sh`; the key option is
`--cache-mode "$BITS,$BITS"`. PR #5 there, open, adds `--draft-cache-mode "$BITS,$BITS"`.
Models, API keys and caches live on `/data`, never in the image. How models get onto `/data`
is not decided.

## CUDA 13.5.1

From `https://developer.download.nvidia.com/compute/cuda/redist/`, file
`<name>/linux-x86_64/<name>-linux-x86_64-<version>-archive.tar.xz`. Hashes are from
`redistrib_13.5.1.json`.

| Name | Version | SHA-256 |
|---|---|---|
| cuda_nvcc | 13.5.79 | `76d11137cd996c32fbc81e6100625767101d6134a7f0a8d53ed6cbe8cb92b98d` |
| cuda_crt | 13.5.79 | `4112b29757a19e88b2a3e580575f067b16e2699d331b4323967ee1951bc7be5c` |
| libnvvm | 13.5.79 | `00f710d7596767458b8fb40ed184d7649ec6861e88666cd96288b5daa46ec130` |
| cccl | 13.3.5.0.6 | `5139f641e72df6b0c64ee9e68cabaeafa9a5e36a4b1f7d370a1dc0dac62dd72f` |
| cuda_cudart | 13.5.76 | `f1d6e5fa74d91c7c18ebeeb13d0067530ad288b6b173b643167a97b8870a3826` |
| libcublas | 13.11.0.59 | `ac479efa183ae2e7913b4fe13299ad5c093613b525f88e55433d9c7ffda04ed1` |
| libcufft | 12.5.0.65 | `62ae0032784ab7f9288269ad6816952660c1ebd4374191df7286e0d20277efa4` |
| libcurand | 10.4.5.76 | `a0032471a9f3ea7b8c04b29c4666fb0e6c4139198334c5ba15943a86806d15cc` |
| libcusolver | 12.4.2.4 | `6d082851398f05b23c79f40eb43135e23e2bc324ccd9751d9880108294af7623` |
| libcusparse | 12.9.8.2 | `fca039044840c759a22aa4b29dc8dcf090d32f626cfc4afdd2454b2d0d43fe9d` |
| libnvjitlink | 13.5.79 | `a1e42017fcf530e351613c1a736e0e439685dd0dfb5731e19882cf428640d3f0` |
| cuda_nvrtc | 13.5.79 | `cbca98465aca0b57ff78c9c0020143dea77aa49d948f889a7bc5917470e65613` |
| cuda_cupti | 13.5.76 | `3687e304bc656c7e0217caa3fa4cefd2c7f8ad11cb37132f7419ecbadba56baa` |
| cuda_nvtx | 13.5.76 | `83b443f536a90eb4ff5152c0bf2ab4dc29cb181d1566d55b8380d9b4990e38fc` |
| cuda_profiler_api | 13.5.76 | `a3f464af85361933d7aabf83eb6852c5c8e5849d999b22ff72b61b50b8e03527` |
| cuda_tileiras | 13.5.79 | `77d8f5ce84e8845d3156238856e890e2aad3f3585ee8be96be0a8409c5633c43` |

LICENSE md5: `1a0943a7dbf4b4b0ec9510009d5180eb`; cccl's is `ec8653f47592a53a19803d8526d8dadc`.

Plan, not tried: one tree at `/usr/local/cuda-13.5` in the target sysroot, with nvcc run from
there. The archives use `lib/`, but `nvcc.profile` looks in `lib64`, so add a symlink. Package
only the run-time `.so` files for the image.

## Findings that save time

**PyTorch**
- Built with scikit-build-core through PEP 517; `setup.py` is a stub. 34 submodules.
- `USE_ROCM` is on by default on Linux; turn it off. Plan: CUDA on; cuDNN, NCCL and MAGMA off.
- It runs small programs while configuring; `cmake-qemu.bbclass` in oe-core covers that when
  cross-compiling.
- `stack.sh` limits the build to `MAX_JOBS=6`, `NVCC_THREADS=1`. The MSI has 32 GB of RAM, so
  limit `PARALLEL_MAKE` for this recipe.

**Triton**
- ExLlamaV3 imports it at start, so it is required.
- Wheel: `triton-3.9.0-cp312-abi3-manylinux_2_27_x86_64.manylinux_2_28_x86_64.whl`, SHA-256
  `5e52ab4e2f1d64f0ac494c9aa723697b793f81a91c4cae4c36608ca0bc4267bf`. 994 MB unpacked.
- At run time it compiles a C launcher with `gcc` and the Python headers, so the production
  image needs both. This is the engine's own need, not an SDK. Garrett has been told and has
  not answered. Put `TRITON_CACHE_DIR` on `/data`.
- It finds the driver with `/sbin/ldconfig -p`, or in the folder named by `TRITON_LIBCUDA_PATH`.
  Setting that avoids depending on the loader cache.

**ExLlamaV3**
- `setup.py` imports torch and builds with `CUDAExtension`, which needs a CUDA torch that runs
  on the build host. Plan: build the extension with CMake and `find_package(Torch)`;
  `exllamav3/util/cuda_flags.py` lists sources and flags and uses only the standard library.
- `stack.sh` used Python 3.12 and `setuptools<82`. Here it is Python 3.14 and setuptools 82.0.1.

**TabbyAPI** has no Anthropic `/v1/messages` endpoint.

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

- Which toolchain builds his Windows apps: MinGW, Swift for Windows, or Microsoft's SDK?
  "Darwin SDK" is taken to mean Swift 6.4, xtool and `darwin.artifactbundle`. Neither SDK is
  written yet, and neither blocks the engine.
- `lspci -nnk` and `lsusb` from both machines, to narrow Wi-Fi drivers and firmware. On the
  MSI you can run them yourself.
- Whether to merge PR #1.
