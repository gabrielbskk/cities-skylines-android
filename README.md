<p align="center">
  <img src="launcher/icon.jpg" width="360" alt="Cities: Skylines – Nintendo Switch Edition cover">
</p>

<h1 align="center">Cities: Skylines — Android Launcher</h1>

<div align="center">

![Cities: Skylines](https://img.shields.io/badge/Cities%20Skylines-Android-092E46?style=for-the-badge)
![Android 10+](https://img.shields.io/badge/Android-10%2B-4AD9C4?style=for-the-badge)
![ARM64](https://img.shields.io/badge/Arch-ARM64-FF8C00?style=for-the-badge)
![License: MIT](https://img.shields.io/badge/License-MIT-092E46?style=for-the-badge)

**Experimental launcher and data importer for the [nx2android](https://github.com/shirai91/nx2android) port of**
**Cities: Skylines – Nintendo Switch Edition (title ID `0100D8800B87C000`, game v1.0.3).**

</div>

---

## What this is

This repository contains only the **Android launcher** and **data importer** — the screen that opens when you install the APK, lets you select the game data pack, verifies integrity (SHA-256 of each file), and launches the native game.

**Does not include game files or signing keys.** You need to bring:
1. The port's base APK (`Cities-Fix.apk` or equivalent, already signed with the port's fixed key)
2. The complete data folder (`CitiesSkylinesNintendoSwitchEdition-data/`, output of `nx2android`)
3. The nx2android private signing key (do not publish this key)

The result is a **separate APK** (launcher) and a **separate data ZIP** — same model we validated on the Samsung S23.

---

## Cities-inspired design

The launcher uses the Nintendo Switch Edition cover artwork and opens in fullscreen landscape mode.

---

## Separate model (APK + ZIP)

As we did on the S23, the game comes in two parts:

| File | Size | What it is |
|------|------|------------|
| `CitiesSkylines.apk` | ~7 MB | Launcher + importer (this repository) |
| `CitiesSkylines-data.zip` | ~2.3 GB | Game data (RomFS, mods, shaders, fonts, env) |

On first launch, the launcher asks you to select the ZIP. Each file is verified against the SHA-256 index carried inside the ZIP, so base, update and DLC packs all import into the same APK. After import, tap **Start game**.

---

## Quick start (Android / S23)

**Tested on:** Samsung Galaxy S23 (Snapdragon 8 Gen 2, Adreno 740) and Samsung Galaxy A16 4G (Helio G99, Mali-G57), both with 8 GB of RAM.

Android 10+ (API 29), ARM64 and a GPU with BC texture support are required.
We recommend **8 GB of RAM** and about **5 GB of free storage** before copying the ZIP.
See [device requirements and memory measurements](docs/requirements.md).

1. Install `CitiesSkylines.apk`.
2. Open the app — it warns that data is not yet installed.
3. Select `CitiesSkylines-data.zip`.
4. Wait for extraction and verification (~2.3 GB).
5. Tap **Start game**.

S23 and Termux specifics: [`ANDROID.md`](ANDROID.md).

---

## Vulkan drivers (Turnip / PanVK)

The game can load an alternative Vulkan driver through `libadrenotools.so` (AArch64 Mesa Turnip for Adreno or PanVK for Mali). Driver ZIPs use the standard adrenotools layout (`meta.json` + `lib*.so`), for example `Turnip-v27.0.0-...zip` (`libvulkan_freedreno.so`) or `PanVK-FristOneRR-v4.0.1.zip` (`libvulkan_panfrost.so`).

**In-game (recommended):** open the pause menu (menu button at the top center or `+`), go to the **Game** tab, scroll down and tap **Vulkan driver**:

- **Import driver (.zip)...** — pick a driver ZIP with the Android file picker. The library is stored in the app's internal `vkdriver/` folder and selected for the next game start.
- **Use system driver** — removes the selection and returns to the GPU vendor's Vulkan driver.
- After either change, close the game when prompted and open it again. The next launch reads `env.txt` (`DM_VK_DRIVER=<library>`, `NX2A_VK_DRIVER_DIR=<internal files>/vkdriver/`) and logs `Vulkan driver <library> through adrenotools, not the system's`.

**From the launcher:** the launcher also has **Import Vulkan driver** and **System driver** buttons on its main screen for the same `vkdriver/` store.

If the custom driver fails to load or does not expose a Vulkan 1.3 GPU, the host automatically falls back to the system driver; the reason is written to `files/log.txt`. The driver picker lives in `GameActivity.java` (a `NativeActivity` subclass) and is exposed through the host's existing extension callback; `patch_host.py` relabels the unused "External resolution" row of the base `libdmhost.so` as "Vulkan driver".

---

## Building the launcher (PC / Linux / macOS)

The launcher compiles with the standard Android SDK tools (aapt2, javac, d8, apksigner). The step-by-step guide for PC, Linux, and macOS is in:

👉 [`BUILD.md`](BUILD.md)

Summary:
```sh
# 1. Have the Android SDK (platform-tools + build-tools) and ANDROID_JAR set
export ANDROID_JAR=/path/to/android.jar
export BUILD_TOOLS=/path/to/build-tools/3x.x.x

# 2. In launcher/, generate shell.apk + classes.dex
python3 build.py

# 3. Package game data into ZIP (uses the full nx2android data folder)
export CITIES_DATA=~/CitiesSkylinesNintendoSwitchEdition-data
python3 pack.py

# 4. Sign the final APK with the port's key
export NX2ANDROID=~/nx2android-src
export NX_SIGNING_KEY=~/.config/nx2android/signing-key.json
export CITIES_HOST=../Cities-Fix.apk   # already-signed base APK
python3 sign.py

# Result: launcher/CitiesSkylines.apk + CitiesSkylines-data.zip
```

---

## Update + DLC support

The **nx2android** pipeline supports porting **base game + update + DLC** — on the Port tab, select the folder with the game's NSP/XCI/NSZ/XCZ files (base, update, DLCs) and click **Port**. The game profile system supports multiple versions/builds.

**This specific Cities build is base game only:** `nx2a-data.json` has `"dlc": []` and `"version": "v1"`. No DLCs or updates are included in this data pack. If you port a version with update/DLC, generate a new ZIP with `pack.py` and import it in the same launcher — the index travels inside the ZIP, the previous install is kept until the new pack verifies, and a failed import restores it.

---

## Repository structure

```
launcher/        Android launcher + importer code (Java, Python)
  AndroidManifest.xml
  ImportActivity.java   Import screen and game launcher
  GameActivity.java     Native game activity + in-game Vulkan driver picker
  DriverStore.java      Driver ZIP import, vkdriver/ store and env.txt update
  patch_host.py         Relabels the base libdmhost.so menu row as "Vulkan driver"
  adrenotools-driverdir.patch  libadrenotools.so change (NX2A_VK_DRIVER_DIR override)
  Pack.java             ZIP extraction + SHA-256 verification
  Check.java            Local importer test
  pack.py               Creates data ZIP with SHA-256 index
  sign.py               Signs final APK (v2) with port key
  build.py              Compiles shell.apk + classes.dex with SDK tools
  icon.jpg              Nintendo Switch Edition cover artwork

BUILD.md              PC / Linux / macOS build tutorial
ANDROID.md            S23 / Termux-specific instructions
docs/                 Additional docs (design, update/DLC)
LICENSE               MIT
```

---

## Disclaimer

This project is a third-party launcher and packager. It is not affiliated with Colossal Order, Paradox Interactive, Nintendo, or the nx2android project. You must dump your own game files and keys from your own Nintendo Switch; no game files or credentials are included in this repository.
