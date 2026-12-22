# PixelTheme Studio — Google Pixel 10a Theme Store

Native Android Theme Store, Custom Theme Creator, and Official Pixel Launcher Settings Hub built specifically for **Google Pixel 10a** (`1080 × 2424`, 20:9 Actua pOLED, Android 16 Material 3 Expressive).

## Files & Downloads

- **Installable APK (57 KB)**: [Download `PixelThemeStudio-pixel10a.apk`](https://raw.githubusercontent.com/nischaymagre28-commits/pixel-theme-studio/main/releases/PixelThemeStudio-pixel10a.apk) (also see [GitHub Releases](https://github.com/nischaymagre28-commits/pixel-theme-studio/releases))
- **Interactive Web Preview**: [`preview/index.html`](preview/index.html) (open in any browser to test themes, creator studio, and launcher settings)
- **Source Code**: `app/src/main/java/com/pixeltheme/studio/`
  - `MainActivity.java` — Material 3 Expressive UI with Store, Create, Icons & Widgets, and Launcher Settings tabs (live dynamic re-theming)
  - `ThemeModel.java` — 8 preset themes, custom theme JSON serialization, tonal palette helpers
  - `ThemeStorePrefs.java` — Persistent preferences & live AppWidget broadcast sync
  - `WallpaperGenerator.java` — 1080×2424 procedural wallpaper engine (`WallpaperManager` + `MediaStore` PNG export)
  - `IconStyler.java` — Custom shaped/monochrome icon renderer & `ShortcutManager.requestPinShortcut` pinner
  - `PixelLauncherPreviewView.java` — Live 20:9 Pixel 10a Home Screen simulator
  - `PixelThemeClockWidget.java` & `PixelThemeGlanceWidget.java` — Real theme-synced home screen widgets
  - `LauncherShortcutHelper.java` — Safe Android Intent launchers for official Pixel Launcher / Android 16 settings
- **Build Script**: `build.sh`

## Install on Google Pixel 10a

### Option A: Direct Install
1. Copy `PixelThemeStudio-pixel10a.apk` to your Pixel 10a.
2. Tap the APK in **Files** and allow **Install unknown apps** if prompted.

### Option B: ADB
```bash
adb install -r PixelThemeStudio-pixel10a.apk
```

## Rebuild from Source

Requires Java 11+ and Android SDK (`build-tools/35.0.0`, `platforms/android-35`).

```bash
./build.sh
```

## Official Pixel Launcher Compatibility

- **Direct Apply (No Root)**:
  - 1080×2424 Wallpaper (Home Screen, Lock Screen, or Both) — triggers Android 16 Monet dynamic colors on Pixel Launcher.
  - Theme-synced **PixelTheme Clock** & **PixelTheme At a Glance** home screen widgets (add via Home Screen long-press → Widgets → PixelTheme Studio).
  - **Themed App Icon Shortcuts** pinned directly onto Pixel Launcher (`Icons` tab → `Pin`).
  - Save 1080×2424 PNG wallpapers to `Pictures/PixelThemeStudio` and Export/Import Theme JSON.
- **Official Pixel Menus (Direct Shortcuts)**:
  - Wallpaper & Style, Pixel Launcher Home Settings, Display & Touch (120Hz / Dark theme), Night Display, Accessibility & Contrast, Search & AI Mode, Notification Dots, Default Home App, and Developer Options.
- **Note**: Stock Google Pixel Launcher (`com.google.android.apps.nexuslauncher`) does not expose a third-party API to silently swap its global grid size, icon pack, or internal layout. Those controls open Google's official menus directly, and optional non-root ADB commands are included in the **Launcher** tab for power users.
