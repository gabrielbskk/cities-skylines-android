# Minimum requirements — Cities: Skylines Android (nx2android port)

| Requirement | Minimum | Notes |
|-------------|---------|-------|
| **Android** | 10 (API 29) | `minSdkVersion="29"` in `AndroidManifest.xml` |
| **Architecture** | ARM64 (aarch64 / arm64-v8a) | Native lib `libdmhost.so` built for ARM64 |
| **GPU** | Adreno or Xclipse (Samsung Exynos) | Must read BC-compressed textures; **Mali and PowerVR are not supported** |
| **Storage** | 2.4 GB free after copying the ZIP | Allow about 5 GB for both copies, plus room for saves and caches |
| **RAM** | Minimum unknown | 8 GB recommended; 6 GB is an untested estimate |
| **File access** | Android file picker | No all-files permission required |
| **Display** | Landscape (sensor) + fullscreen | `sensorLandscape`, `Theme.Material.NoActionBar.Fullscreen` |

## Tested device

**Samsung Galaxy S23** — 8 GB RAM, Adreno 740. Android reported 6.91 GiB of usable physical memory.

### Memory measurements

The December 25, 2026 session covered **both the menu and active gameplay in a city**. We collected 56 samples at five-second intervals from 10:42:13 to 10:46:53. The log does not mark scene changes or city size, so the readings cannot be attributed to either scene individually.

| Measurement | Value | Source |
|---|---:|---|
| Initial proportional memory (PSS) | 2.56 GiB | `dumpsys meminfo` |
| Graphics included in initial PSS | 1.60 GiB | `dumpsys meminfo` |
| Highest observed resident high-water mark | 1,229 MiB | `/proc/<pid>/status` (`VmHWM`) |
| Lowest available system memory | 672 MiB | `/proc/meminfo` (`MemAvailable`) |
| RSS reported at exit | 3.0 GB | Android `ApplicationExitInfo` |

Android's graphics accounting differs from the process counters in `/proc`. Do not add these readings together or treat `VmHWM` as the game's total memory footprint. Android recorded `EXIT_SELF` (status 0), not a low-memory kill.

## Not supported

- **Mali** or **PowerVR** GPUs — cannot read the BC-compressed textures used by the game, per the nx2android port requirements.

## Source

Requirements derived from `launcher/AndroidManifest.xml`, the nx2android README (GPU texture requirement), and the validated Samsung S23 installation.
