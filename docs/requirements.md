# Minimum requirements — Cities: Skylines Android (nx2android port)

| Requirement | Minimum | Notes |
|-------------|---------|-------|
| **Android** | 10 (API 29) | `minSdkVersion="29"` in `AndroidManifest.xml` |
| **Architecture** | ARM64 (aarch64 / arm64-v8a) | Native lib `libdmhost.so` built for ARM64 |
| **GPU** | Adreno or Xclipse (Samsung Exynos) | Officially must read BC-compressed textures; see the Galaxy A16 report below |

> **Note on Mali:** nx2android lists Adreno/Xclipse as required for BC textures and does not officially support Mali or PowerVR. A community test on a Galaxy A16 4G (Helio G99, Mali-G57) reported the port running, so Mali devices may work in practice, but support is not guaranteed and performance/image quality have not been measured.
| **Storage** | 2.4 GB free after copying the ZIP | Allow about 5 GB for both copies, plus room for saves and caches |
| **RAM** | Minimum unknown | 8 GB recommended; 6 GB is an untested estimate |
| **File access** | Android file picker | No all-files permission required |
| **Display** | Landscape (sensor) + fullscreen | `sensorLandscape`, `Theme.Material.NoActionBar.Fullscreen` |

## Tested devices

| Device | SoC / GPU | RAM | Result |
|---|---|---|---|
| **Samsung Galaxy S23** | Snapdragon 8 Gen 2 / Adreno 740 | 8 GB | Works; memory measured below |
| **Samsung Galaxy A16 4G** | MediaTek Helio G99 / Mali-G57 | 8 GB | Reported running (December 25, 2026 user test) |

### Samsung Galaxy S23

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

### Samsung Galaxy A16 4G

- **Model tested:** Samsung Galaxy A16 4G (MediaTek Helio G99, 8 GB RAM)
- **Result:** the launcher/import flow completed and the game ran.
- **Not yet measured:** frame rate, memory usage, sustained play time, and any visual artifacts. This is a single user report; no logs were collected.

## Not supported

- **PowerVR** GPUs.
- **Mali GPUs:** not officially supported by nx2android (BC-compressed textures); see the Galaxy A16 4G report above for the one working Mali test.

## Source

Requirements derived from `launcher/AndroidManifest.xml`, the nx2android README (GPU texture requirement), and the validated Samsung S23 installation.
