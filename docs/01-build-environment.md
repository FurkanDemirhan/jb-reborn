# 01 — Build environment (macOS M1 Max → Colima → Rosetta → Ubuntu 14.04 amd64 container)

## 1. Why this shape

- Android 4.2.2's build only supports **x86 Linux hosts**. We are on **arm64 macOS**.
- Option "Docker with QEMU amd64 emulation" works but is very slow for a full AOSP build.
- Option "Docker/Colima VM + **Rosetta for Linux**" runs **x86_64** Linux binaries at near-native speed
  through Apple's Virtualization framework (macOS 13+; this Mac is macOS 27.2.1, Rosetta present).
- **Critical limitation:** Rosetta for Linux runs **x86_64 only**. It does **not** run 32-bit x86 (i386)
  binaries *(**confirmed by spike S0.2**: the Rosetta binfmt entry matches only ELF64/x86_64)*.
  Android 4.2.2 builds host tools as 32-bit (`-m32`) and ships 32-bit prebuilts (ARM cross-compiler,
  etc.). Therefore **the whole build must be made 64-bit-host clean** →
  [02-host-64bit-port.md](02-host-64bit-port.md). This is exactly the "enable x86_64 compiling" step.

## 2. Runtime choice

| Option | Rosetta | Needs sudo | Notes |
|--------|---------|-----------|-------|
| **Colima + docker CLI** (recommended) | yes (`--vm-type vz --vz-rosetta`) | **no** | brew-only, scriptable, open source |
| OrbStack | yes | no | very fast file sharing; closed source, free for personal use |
| Docker Desktop | yes | **yes** (privileged helper) | heavier, licence terms |

**Decision D-001:** Colima. The sudo password offered in chat is therefore **not needed**; it was
shared in plain text, so consider changing it.

Install (Phase 0, after the user's go-ahead):

```bash
brew install colima docker docker-buildx docker-compose repo
```

Start (VM is arm64, containers are `linux/amd64` through Rosetta):

```bash
colima start --vm-type vz --vz-rosetta --mount-type virtiofs \
  --cpu 9 --memory 40 --disk 200 \
  --mount /Volumes/Android-Source:w
```

- 64 GB host RAM → 40 GB to the VM is plenty (4.2.2 needs ~16 GB for a comfortable `-j9`).
- `--disk 200`: VM disk image lives under `~/.colima` on the internal volume (sparse). Holds `out/` + ccache volumes.
- Re-check flags against the current Colima README when installing (flags change).

## 3. Container image (`docker/Dockerfile`, to be written in Phase 1)

Base: **`--platform=linux/amd64 ubuntu:14.04`** (reasons: GNU make **3.81** — 3.82 breaks old Android makefiles;
Python **2.7** default; gcc **4.6/4.7/4.8** available; `schema2` image manifest so modern Docker can pull it).
Fallback if the tag is unusable: build the rootfs with `debootstrap` and `docker import`.

Planned contents (64-bit only — **no `:i386`/multilib packages on purpose**, so any lingering 32-bit
dependency fails loudly and gets fixed instead of silently emulated):

- toolchain: `build-essential gcc-4.6 g++-4.6 gcc-4.7 g++-4.7` (host compiler selectable), `make` 3.81, `flex bison gperf`
- scripting: `python2.7`, `perl`, `git`, `curl`, `zip unzip`, `xsltproc libxml2-utils python-markdown`
- libs (native 64-bit): `libncurses5-dev libx11-dev libreadline-dev libgl1-mesa-dev zlib1g-dev libssl-dev`
- Java: **JDK 6** (candidate: Azul Zulu 6 x86_64 archive) — 4.2.x's `main.mk` has a Java-version gate
  (to verify); fallback OpenJDK 7 + patched gate. Decide in spike S0.5.
- speed: `ccache` (cache dir = named volume, 30–50 GB), `lzop`, `schedtool`
- ARM cross toolchain (see 02): replacement 64-bit-host `arm-linux-androideabi-4.6/4.7` — candidate: NDK r8e/r9d
  `linux-x86_64` toolchains (verify availability/URLs before download).

## 4. Mounts and where things live

| What | Where | Why |
|------|-------|-----|
| Source (`aosp-4.2.2/`), patches, docs | host volume, bind-mounted RW at `/work` | editable from macOS; case-sensitive APFS so Linux semantics hold |
| `out/` (`OUT_DIR`) | **Docker named volume** `jbr-out` | ext4 inside VM → far faster small-file I/O than virtiofs |
| ccache | named volume `jbr-ccache` | same |
| Android 10 reference | host volume, bind-mounted **read-only** | never modified |

Spike S0.4 measures virtiofs vs. named-volume small-file performance and can overturn this
(Decision D-004 is provisional).

Helper `scripts/dsh` (to write): `docker run --rm -it --platform linux/amd64 -v …/aosp-4.2.2:/work/src -v jbr-out:/work/out -v jbr-ccache:/ccache -e OUT_DIR_COMMON_BASE… jbr-builder bash`.

## 5. Phase-0 spikes (each has a pass criterion; results go in BUILD-LOG.md)

| ID | Spike | Pass criterion | If it fails |
|----|-------|---------------|-------------|
| S0.1 | Colima up; `docker run --platform linux/amd64 alpine uname -m` | prints `x86_64`; speed: `openssl speed`/compile is not QEMU-slow | check Rosetta install (`softwareupdate --install-rosetta`), try OrbStack |
| S0.2 | Run a tiny **i386** ELF in an amd64 container | expected: fails (Rosetta = x86_64 only). Confirms the 64-bit port is mandatory | if it *works*, 02 gets easier but keep 64-bit goal |
| S0.3 | `ubuntu:14.04` amd64 pull; gcc 4.6/4.7, make 3.81, python2.7 present | all versions as expected | debootstrap rootfs |
| S0.4 | File-I/O benchmark: create/stat/delete 200k small files on virtiofs bind mount vs named volume; plus `git status` on a 50k-file repo | pick `out/` location with data | keep named volume |
| S0.5 | JDK 6 (Zulu 6) and OpenJDK 7 run under Rosetta; `javac` a hello world | at least one runs stably | other JDK / patch gate |
| S0.6 | `gcc -m64` hello-world and a `-j9` compile of some medium C project (e.g. zlib) | near-native speed | tune VM CPU/RAM |
| S0.7 | Optional: install `tonistiigi/binfmt --install 386` and run the i386 ELF via qemu-user | works but slow | n/a — only a fallback for stragglers |

## 6. Fallbacks (in order)

1. Hybrid: Rosetta for everything x86_64, **qemu-user (i386 binfmt)** only for the *few* 32-bit binaries we cannot replace. Colima already registers `qemu-i386` by default (S0.7), so this works today.
   Keeps the "no QEMU for the bulk of the build" goal.
2. Full amd64 emulation container (QEMU) — works, slow; **user-approved last resort** (acceptable whenever nothing else works).
3. ~~Cloud x86 box~~ — ruled out (user cannot afford it).
