# Skyline Realm

Isometric floating-island Android RPG & city builder with leveling companion pets (styled after [Skyline Builder](https://github.com/therealbonz/skyline-builder)).

## Controls

| Action | How |
| --- | --- |
| Move | Hold arrow buttons (`▲▼◀▶`) or tap any empty tile |
| Fight | Tap a monster (your pet fights with you) |
| Gather | Tap trees, rocks, ore veins, or berry bushes (your pet auto-gathers nearby nodes!) |
| Build | Pick a card below, tap **Place** or any tile (clears trees/rocks) |
| Upgrade | Tap any placed building |
| Travel | Tap **Sky Dock** or the island button (top-right) |
| Gear & Pets | Tap **Hero & Pet** to forge gear, unlock/equip/feed pets (`Lv 1–10`) |
| Save Backup | Inside **Hero & Pet**, copy or restore a `SKYR1:` backup code |
| Heal | Tap **Potion** or stand by a **Hearth** |
| Help | Tap **`?`** (top-right) anytime |

Progress auto-saves and buildings produce resources while you're away (up to 4 hours).

## Install APK

1. Download the latest `SkylineRealm-debug.apk` from [GitHub Releases](https://github.com/therealbonz/skyline-realm/releases/latest) (auto-built on every push to `main`).
2. Open the file and allow **Install unknown apps** if prompted.
3. Tap **Install** and launch **Skyline Realm**.

## Build & Test

```bash
./gradlew testDebugUnitTest assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`
