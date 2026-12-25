# Minimum requirements — Cities: Skylines Android (nx2android port)

| Requirement | Minimum | Notes |
|-------------|---------|-------|
| **Android** | 10 (API 29) | `minSdkVersion="29"` in `AndroidManifest.xml` |
| **Architecture** | ARM64 (aarch64 / arm64-v8a) | Native lib `libdmhost.so` built for ARM64 |
| **GPU** | Adreno or Xclipse (Samsung Exynos) | Must read BC-compressed textures; **Mali and PowerVR are not supported** |
| **Storage** | ~2.4 GB free | Size of `CitiesSkylines-data.zip` |
| **RAM** | Not formally specified | Tested on Samsung S23 (8 GB) |
| **Permissions** | Storage (read/write) | `READ_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE` |
| **Display** | Landscape (sensor) + fullscreen | `sensorLandscape`, `Theme.Material.NoActionBar.Fullscreen` |

## Tested device

- **Samsung S23** (Android, Adreno/Xclipse GPU) — running normally

## Not supported

- **Mali** or **PowerVR** GPUs — cannot read the BC-compressed textures used by the game, per the nx2android port requirements.

## Source

Requirements derived from `launcher/AndroidManifest.xml`, the nx2android README (GPU texture requirement), and the validated Samsung S23 installation.
