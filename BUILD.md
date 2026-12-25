# Build the launcher — PC / Linux / macOS

Step-by-step guide to compile the Cities: Skylines (nx2android port) Android launcher on a computer. This guide is **separate** from the S23 account (see [`ANDROID.md`](ANDROID.md)) and follows the same line as the Switch library porting tutorial: you take the game files, set up the SDK, compile the launcher, package the data, and sign the APK.

---

## Prerequisites

| Tool | For | How to get |
|------|-----|------------|
| Android SDK (platform-tools + build-tools) | aapt2, zipalign, adb | Android Studio → SDK Manager, or `commandline-tools` |
| `android.jar` (API 29+) | Java compilation | Inside the SDK: `platforms/android-29/android.jar` |
| JDK 8 or 11 | `javac` | Adoptium, Oracle, or system |
| Python 3 | `build.py`, `pack.py`, `sign.py` | python.org / brew / apt |
| nx2android checkout | `sign.py` needs `nxnative/dm/android/apk/apksign.py` | `git clone https://github.com/shirai91/nx2android` |
| Port signing key | `sign.py` signs the APK | `~/.config/nx2android/signing-key.json` (do not publish) |
| Already-signed base APK | `sign.py` extracts `libdmhost.so` and assets from it | `Cities-Fix.apk` (from your working port) |
| Game data folder | `pack.py` creates the ZIP | `CitiesSkylinesNintendoSwitchEdition-data/` (nx2android output) |

---

## Environment variables

Export before starting (adjust paths to your system):

```sh
# Android SDK
export ANDROID_HOME=$HOME/Library/Android/sdk        # macOS
export ANDROID_HOME=$HOME/Android/Sdk                # Linux
export ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk       # Windows (PowerShell: $env:ANDROID_HOME=...)

export ANDROID_JAR="$ANDROID_HOME/platforms/android-29/android.jar"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"  # or the installed version

# nx2android (for sign.py)
export NX2ANDROID=$HOME/nx2android-src
export NX_SIGNING_KEY=$HOME/.config/nx2android/signing-key.json

# Base APK of the port (already signed with the fixed key)
export CITIES_HOST=$HOME/Cities-Fix.apk

# Complete game data folder (nx2android output)
export CITIES_DATA=$HOME/CitiesSkylinesNintendoSwitchEdition-data
```

Add these lines to your `~/.bashrc`, `~/.zshrc`, or equivalent to persist.

---

## Step 1 — Compile the launcher (shell.apk + classes.dex)

In the `launcher/` folder of the repository:

```sh
cd launcher
python3 build.py
```

What `build.py` does:
1. Compiles the `icon.jpg` resource with `aapt2 compile`
2. Links `AndroidManifest.xml` with `aapt2 link` → `shell.apk`
3. Compiles `ImportActivity.java`, `GameActivity.java`, `DriverStore.java` + `Pack.java` with `javac`
4. Transpiles classes to DEX with `d8` → `dex/classes.dex`

Expected output: `launcher/shell.apk`, `launcher/dex/classes.dex`, `launcher/index.tsv`.

---

## Step 2 — Package the game data (ZIP)

`pack.py` reads the complete nx2android data folder and produces `CitiesSkylines-data.zip` with a SHA-256 index (`index.tsv`) embedded in the APK at signing time.

```sh
python3 pack.py
```

Output: `CitiesSkylines-data.zip` (~2.3 GB) at the repository root.

> `pack.py` validates that the data folder contains the expected files (`RomFS/`, `mods/main.patched.bin`, `env.txt`, `nx2a-data.json`, `shaders.dmsv`, `nintendo_ext.ttf`). Set `CITIES_DATA` if the folder is not at the default `~/CitiesSkylinesNintendoSwitchEdition-data`.

---

## Step 3 — Sign the final APK

`sign.py` assembles the final APK by combining `shell.apk`, the `libdmhost.so` and assets from the base APK, the DEX classes, the `index.tsv`, and third-party licenses, then signs with **APK Signature Scheme v2** using the port's key.

`sign.py` also runs `patch_host.py` on the base APK's `libdmhost.so`: it relabels the host's unused **External resolution** pause-menu row (and its Chinese label) as **Vulkan driver**, so the row invokes `GameActivity.openExternalCanvasMenu()` — the in-game driver picker. The row is shown by the host only when the activity class defines that method; `GameActivity.java` does. If the base APK's library does not contain the expected strings, `sign.py` stops with an error instead of producing a broken APK.

When `ADRENOTOOLS_DIR` is set, `sign.py` additionally packages these five libraries from the nx2android build's adrenotools output (`dm/third_party/libadrenotools` with `adrenotools-driverdir.patch` applied):

```
libadrenotools.so  libhook_impl.so  libmain_hook.so  libfile_redirect_hook.so  libgsl_alloc_hook.so
```

The patched `libadrenotools.so` overrides the driver directory from the `NX2A_VK_DRIVER_DIR` environment variable (written into `env.txt` by `DriverStore.java`), because the host rejects unknown `DM_*` settings. Without `ADRENOTOOLS_DIR`, the APK has no driver-loading support (system Vulkan only).

```sh
python3 sign.py
```

Output: `CitiesSkylines.apk` (signed launcher, ~7 MB).

Verify the signature:

```sh
apksigner verify --print-certs CitiesSkylines.apk
```

The CN should match the port's key (`CN=nx2a probe` in our case).

---

## Step 4 — Local testing (optional)

Before distributing, validate that the importer accepts the ZIP and rejects incompatible packs:

```sh
javac -d /tmp/testclasses launcher/Pack.java launcher/Check.java
java -cp /tmp/testclasses org.nx2a.t0100d8800b87c000.Check CitiesSkylines-data.zip /tmp/teststage
# Expected: "SHA-256 OK: 4155"
#           "Wrong pack rejected: ..." (with a fake index)
```

---

## Command summary

```sh
export ANDROID_JAR=.../android.jar
export BUILD_TOOLS=.../build-tools/34.0.0
export NX2ANDROID=~/nx2android-src
export NX_SIGNING_KEY=~/.config/nx2android/signing-key.json
export CITIES_HOST=~/Cities-Fix.apk
export CITIES_DATA=~/CitiesSkylinesNintendoSwitchEdition-data
export ADRENOTOOLS_DIR=~/at-build/out   # libadrenotools.so + 4 hook libs (optional; needed for custom drivers)

cd launcher
python3 build.py
cd ..
python3 pack.py
python3 sign.py
apksigner verify --print-certs CitiesSkylines.apk
```

Final output (for distribution):
- `CitiesSkylines.apk` → GitHub Releases
- `CitiesSkylines-data.zip` → GitHub Releases (or separate delivery)

---

## By platform

### Linux
Install the Android SDK via `commandline-tools` or Android Studio. `aapt2`, `d8`, `zipalign` are in `build-tools/<version>/`. Java via `openjdk-11-jdk` or Adoptium.

### macOS
Install Android Studio or `commandline-tools`. Use `brew install openjdk@11` if needed. On Apple Silicon Macs, the SDK works normally (the launcher runs on the Android device, not on the Mac).

### Windows
Install Android Studio. Use PowerShell or Git Bash. Environment variables use `%LOCALAPPDATA%\Android\Sdk`. Paths in `build.py`/`sign.py` use `pathlib`, working on any platform.

---

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `Missing aapt2: set BUILD_TOOLS` | Point `BUILD_TOOLS` to the SDK's `build-tools/<version>/` folder |
| `bootstrap class path not set` | javac warning with `--release 8`; does not affect operation |
| `sign.py: No such file apksign.py` | Confirm `NX2ANDROID` points to the nx2android checkout |
| `CITIES_DATA: Set ... to a complete data directory` | Confirm `CITIES_DATA` points to the folder with `RomFS/`, `mods/`, etc. |
| APK won't install | Confirm `CITIES_HOST` points to an APK already signed with the same key |

---

## Next: install on device

See [`ANDROID.md`](ANDROID.md) for installation and usage instructions on Android (including the S23 flow with separate APK and ZIP).
