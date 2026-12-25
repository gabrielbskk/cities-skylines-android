# Android / S23 — specific instructions

Installation and usage guide for the launcher on Android, focused on the flow we validated on the Samsung S23. To build the launcher on PC, see [`BUILD.md`](BUILD.md).

---

## Separate model (APK + ZIP)

As on the S23, the game comes in two parts delivered separately:

| File | Size | Where |
|------|------|-------|
| `CitiesSkylines.apk` | ~5 MB | Launcher + importer |
| `CitiesSkylines-data.zip` | ~2.3 GB | Game data (RomFS, mods, shaders, fonts) |

---

## Device installation

1. **Install the APK**
   ```sh
   adb install CitiesSkylines.apk
   # or, with root:
   su -c "pm install -r CitiesSkylines.apk"
   ```

2. **Check available storage**
   Allow about 5 GB for the ZIP and extracted files together, or at least 2.4 GB free if the ZIP is already on the device. The Android file picker grants access to the selected ZIP without broad storage permissions.

3. **Open the app**
   The launcher shows "Checking game data…" and, since there is no data yet, asks you to select the ZIP.

4. **Select the data ZIP**
   Use the Android file picker and choose `CitiesSkylines-data.zip`. The importer extracts and verifies each file against the SHA-256 index.

5. **Start the game**
   After verification, tap **Start game**. The native game (`NativeActivity` with `libdmhost.so`) launches.

---

## Valid settings on the S23

| Setting | Value | How |
|---------|-------|-----|
| Fullscreen (stretch) | `display=2` | Written to `settings.txt` by the importer |
| Language | English (default) | `env.txt` with `DM_LANG=en-US` |
| Orientation | Landscape (sensor) | `screenOrientation="sensorLandscape"` in manifest |
| Min SDK | API 29 (Android 10) | `uses-sdk minSdkVersion="29"` |

---

## Update without uninstalling

The APK uses the same `package` (`org.nx2a.t0100d8800b87c000`) and the same signing key as the port. Update with:

```sh
adb install -r CitiesSkylines.apk
```

Already-imported data and saves are kept. New installations use English and fullscreen.

---

## Update + DLC support

The **nx2android** pipeline supports porting **base game + update + DLC**. This specific Cities build is base game only (`dlc: []` in `nx2a-data.json`). If you port a version with update/DLC, generate a new `index.tsv` with `pack.py` and a new ZIP — the importer verifies automatically against the new index.

---

## Data location on device

```
/sdcard/Android/data/org.nx2a.t0100d8800b87c000/files/
├── RomFS/
├── mods/
├── shaders.dmsv
├── nintendo_ext.ttf
├── env.txt
├── nx2a-data.json
└── settings.txt   (created by importer: display=2)
```

Saves are in `.../files/saves/`. Uninstalling the app may delete them — back them up first.

---

## Disclaimer

Third-party launcher and packager. Not affiliated with Colossal Order, Paradox, Nintendo, or nx2android. Dump your own game files and keys from your own Switch.
