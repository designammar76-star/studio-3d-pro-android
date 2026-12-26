# Studio 3D Pro — App Icon

## Visual direction
- Futuristic geometric object: an isometric cube assembled from interlocking angular faces.
- Dominant signal: Studio red `#E53935`.
- Supporting palette: graphite `#0B0F14`, raised charcoal `#151B23`, metallic gray `#B0B0B0`.
- No wordmark or tiny lettering: the symbol remains legible at launcher sizes.
- Adaptive icon foreground keeps the cube inside the Android safe zone; background is a solid graphite field.

## Assets
- `res/mipmap-anydpi/ic_launcher.xml`: legacy vector launcher icon for Android versions below API 26.
- `res/mipmap-anydpi-v26/ic_launcher.xml`: Android adaptive icon.
- `res/drawable/ic_launcher_foreground.xml`: scalable foreground symbol.
- `res/drawable/ic_launcher_background.xml`: adaptive icon background.

The rendered concept image is the visual reference; these vector assets are the scalable Android launcher implementation. They intentionally avoid shipping a large raster image in the APK.
