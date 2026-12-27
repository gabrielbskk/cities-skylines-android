# Update + DLC support — Cities: Skylines (nx2android)

## Conclusion

**The nx2android pipeline supports porting base game + update + DLC.** On the nx2android **Port** tab, select the folder with the game's NSP/XCI/NSZ/XCZ files (base game, update, DLCs) and click **Port**. The game profile system supports multiple versions and builds.

## This Cities build

The current `nx2a-data.json` data pack file shows:

```json
{
  "title_id": "0100D8800B87C000",
  "name": "Cities: Skylines - Nintendo Switch Edition",
  "package": "org.nx2a.t0100d8800b87c000",
  "version": "v1",
  "display": "1.0.3",
  "language": "en-US",
  "dlc": [],
  "sysdata": []
}
```

- `"dlc": []` — no DLC included in this data pack
- `"version": "v1"` — base game version
- `"display": "1.0.3"` — display version (game v1.0.3)

**Therefore: this specific build is base game only.** No DLCs or updates are included.

## How to port a version with update/DLC

1. In nx2android, on the **Port** tab, select the folder containing:
   - The base game NSP/XCI
   - The update NSP/XCI
   - The DLC NSP/XCI (if any)
2. Click **Port**. The porter generates a new data folder with the combined content.
3. Generate the new pack with `pack.py`:
   ```sh
   python3 pack.py
   ```
   This produces a new `CitiesSkylines-data.zip` with its own `index.tsv`
   as the first entry inside the ZIP.
4. Import the new ZIP in the same launcher APK. No re-signing is needed:
   the importer reads the index from the ZIP, verifies each file against
   it, and only then swaps the installed data. If the import fails, the
   previous version is restored. The launcher shows the imported game
   version from `nx2a-data.json`.

## References in nx2android

- `README.md` line 90: "choose the folder with the game's NSP, XCI, NSZ or XCZ files (base game, update, DLC) and click **Port**"
- `nxnative/dm/games/README.md`: `build <ver> <display version> <module>=<build ID>…` — one line per game version (base, update)
- `nxnative/dm/games/README.md`: `shader_versions` — versions whose union forms the shader tables

## Note about the S23

On the Samsung S23, we tested a clean install with the base game data ZIP. Update/DLC import has not been tested on this device with a real update pack yet. The importer mechanism (in-ZIP SHA-256 index + verified swap with rollback) is generic and was tested with a synthetic pack; old packs without an in-ZIP index still import through the index embedded in the APK.
