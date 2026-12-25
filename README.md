# Cities: Skylines — Android launcher

Private Android 10+ ARM64 launcher and data importer for the experimental
[nx2android](https://github.com/shirai91/nx2android) port (game version 1.0.3).
This repository covers the launcher and packaging only. It requires an existing
working host APK and its matching local data. No game files or credentials are included.

## Local build (Termux + Ubuntu PRoot)

Run from the checkout. Place the working base APK at `../Cities-Fix.apk`
and the unmodified English data folder at `~/CitiesSkylinesNintendoSwitchEdition-data`.
Use the original `en.locale`, not a translated replacement. The signing step expects
the nx2android checkout and existing private signing key at the Ubuntu paths in `sign.py`.

```sh
python3 pack.py
ANDROID_JAR=/path/to/android.jar bash build.sh
proot-distro login ubuntu -- bash -ec "cd '$PWD' && python3 sign.py"
apksigner verify CitiesSkylines.apk
```

Install the APK and select its matching `CitiesSkylines-data.zip` on first launch.
Each ZIP entry is checked against a SHA-256 index embedded in the APK.
Existing data and language preferences are retained on upgrade. New installations
use English and full-screen stretch. Saves are separate from imports; uninstalling
the app may delete them. Back them up first.
