# Skyline Realm

A native Kotlin Android isometric floating-island **Action RPG + City Builder**, built in the same architectural and visual style as [Skyline Builder](https://github.com/therealbonz/skyline-builder).

## How to Play

1. **Move & Camera** — Tap any empty tile to walk there. Drag to pan, pinch to zoom, and tap **Hero** to snap the camera back to your character.
2. **Fight Monsters** — Tap any roaming monster to attack with your Sword for Gold, XP, loot, and bonus Potions. Your **Watchtowers** automatically shoot nearby monsters.
3. **Companion Pets** — You start with a loyal **Sky Pup** that follows you across every island and joins combat. Tap **Hero & Pet** to unlock and equip **Ember Fox** (stronger melee) or **Crystal Owl** (ranged bolts + `+20% XP`).
4. **Cut Trees & Mine Rocks** — Tap trees to chop Wood (**Axe**), boulders/veins to mine Stone, Iron & Crystal (**Pickaxe**), and Berry Bushes to heal and collect Potions. Cleared nodes regrow automatically.
5. **Build & Upgrade** — Pick a building from the bottom **BUILD** dock and tap any green tile to place it. Tap a placed building to upgrade it or demolish it for a 50% refund.
6. **Travel Between Islands** — Tap the island button (top-right) or walk to your **Sky Dock** to unlock and travel between all 5 floating islands (**Meadow Isle**, **Coastal Cay**, **Sakura Haven**, **Frost Peak**, and **Ember Spire**). Each island preserves its own buildings, resources, and monsters.
7. **Heal & Stay Safe** — Stand beside a **Hearth** to recover HP quickly (monsters leave you alone there), or tap the red **Potion** button during battle. If knocked out, you respawn safely at the Hearth.
8. **In-Game Help** — Tap the **`?`** button in the top-right bar anytime to reopen the How to Play guide (it also opens once automatically on first launch).
9. **Auto-Save & Offline Progress** — Progress saves automatically, and your unlocked buildings keep producing resources while you're away (up to 4 hours).

## Features

- **5 Floating Islands & 10 Monsters**: Moss Slime, Timber Goblin, Shell Crab, Sand Raider, Petal Sprite, Oni Scout, Ice Wisp, Yeti Brute, Magma Imp, and the boss-tier **Obsidian Golem**.
- **9 Isometric Buildings**:
  - **Sky Dock** — Island travel & passive trade Gold
  - **Hearth** — Safe respawn point & heals nearby HP
  - **Cottage** — Raises Max HP & produces Gold
  - **Lumber Mill** — Produces Wood & boosts Axe chopping power
  - **Quarry** — Produces Stone & boosts Pickaxe mining power
  - **Blacksmith** — Boosts ATK/DEF & opens the **Forge**
  - **Watchtower** — Fires glowing arrows automatically at nearby monsters
  - **Herbalist** — Crafts healing Potions periodically
  - **Crystal Shrine** — Produces Crystal & boosts XP and Crit chance
- **Hero & Forge Upgrades**: Upgrade your **Sword**, **Axe**, **Pickaxe**, and **Armor** from Wood → Stone → Iron → Crystal → Ember tiers.
- **Day / Sunset / Night Cycle & Ambient Effects**: Dynamic sky gradients, lighting tints, drifting clouds, sakura petals, snowflakes, volcanic embers, floating damage/loot numbers, hit flashes, screen shake, and haptics.

## Install APK on Android

1. Download `SkylineRealm-debug.apk` to your Android phone (or build it below).
2. Open the downloaded `.apk` file.
3. If prompted, tap **Settings** and allow **Install unknown apps** for your browser or Files app.
4. Tap **Install**, then launch **Skyline Realm**.

## Build & Test

Requires JDK 17+ and Android SDK (`compileSdk 35`, `minSdk 26`).

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
