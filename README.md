# Now Playing (Fabric, Minecraft 1.21.1)

Shows the music from Sonora on screen. Press **H** for the media player and settings.

## Build (Windows)
1. Install Java 21 (Temurin JDK 21 from adoptium.net).
2. Unzip this folder, open it, type `cmd` in the address bar, press Enter.
3. Run `gradlew.bat build` (the first run downloads a lot and takes a while).
4. The mod is `build\libs\nowplaying-2.0.0+1.21.1.jar`. Ignore any `-sources` jar.

Linux: `./gradlew build`.

## Install
Install Fabric Loader for 1.21.1, then put these in `.minecraft/mods`:
- `nowplaying-2.0.0+1.21.1.jar`
- Fabric API for 1.21.1

## Use
- **H**: open or close the menu. Rebind in the HUD tab.
- Tabs: Player, Fun (jukebox, note particles), Themes, Style (color, font, animation, visualizer, cover, bar, shape), HUD, Widgets.
- "Move things" (HUD or Widgets tab): drag the player and widgets, then press Esc.
- "Sonora only" off: if Sonora is not found, other media apps are shown.
- Bundled fonts are under the SIL Open Font License (see assets/nowplaying/font).

## How it reads your music
- Windows: a hidden PowerShell helper (`config/nowplaying/bridge.ps1`) reads Windows media
  controls. It runs with `-ExecutionPolicy Bypass`, which some antivirus tools question.
  You can read the script before running the mod.
- Linux: needs `playerctl`. Sandboxed (Flatpak) launchers may block it.
- macOS: not supported.

## No Java on your PC?
Upload the folder's contents (including the hidden `.github` folder) to a new GitHub
repository. Open Actions, wait for "build" to finish, download `nowplaying-jar`.

## If something fails
Send the first error from the build output, or `.minecraft/logs/latest.log`.
If the menu says nothing is playing, check `config/nowplaying/bridge-error.log`.
