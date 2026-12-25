# Design — Cities: Skylines visual inspiration

## Color palette

Extracted from the launcher icon (`launcher/icon.xml`) and the game interface:

| Color | Hex | Use |
|-------|-----|-----|
| Deep blue | `#092E46` | Launcher background, panels, secondary text |
| Cyan / turquoise | `#4AD9C4` | Highlights, icons, progress bars |
| Orange | `#FFB54C` | Accents, action buttons, UI elements |
| White | `#FFFFFF` | Main text, strokes, contrast |

## Launcher icon

Vector (`launcher/icon.xml`, 108×108 dp), inspired by the Cities: Skylines visual identity:
- Deep blue background
- Cyan blocks suggesting city zoning
- White traced line as a road
- Orange circle as sun/location

## Import screen

- Background: deep blue (`#092E46`)
- Title: white, 28 sp, centered
- Progress bar: native Android style, cyan when filled
- Button: white text, cyan/orange background
- Orientation: landscape (sensor)
- Fullscreen: `Theme.Material.NoActionBar.Fullscreen`

## Why this design

The user requested a "new, unique look inspired by Cities itself." The launcher keeps the game's visual identity so that, when opening the app, the player already recognizes the Cities brand even before starting the native game.

## Related files

- `launcher/icon.xml` — vector icon
- `launcher/AndroidManifest.xml` — fullscreen theme, landscape orientation
- `launcher/ImportActivity.java` — colors and layout of the import screen
- `README.md` — main page with brand colors (badges)
