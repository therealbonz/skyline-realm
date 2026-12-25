# Skyline Realm

A native Kotlin Android isometric floating-island **Action RPG + City Builder**, built in the same architectural and visual style as [Skyline Builder](https://github.com/therealbonz/skyline-builder).

## Features

- **Tap-to-Move & Tap-to-Act Isometric Gameplay**: Tap empty tiles to explore, monsters to fight, trees to chop, rocks/ores to mine, berry bushes to forage, or buildings to inspect and upgrade.
- **Fight Random Monsters Across 5 Biomes**: Battle Moss Slimes, Timber Goblins, Shell Crabs, Sand Raiders, Petal Sprites, Oni Scouts, Ice Wisps, Yeti Brutes, Magma Imps, and the boss-tier **Obsidian Golem**. Earn Gold, XP, resource drops, and bonus Potions.
- **Cut Trees & Mine Rocks**: Harvest Oak, Palm, Sakura, Frost Pine, and Ancient Trees with your **Axe**, and Stone Boulders, Iron Veins, Crystal Clusters, and Obsidian Spires with your **Pickaxe**. Nodes regrow automatically over time.
- **Move Between 5 Floating Islands**: Unlock and sail between **Meadow Isle**, **Coastal Cay**, **Sakura Haven**, **Frost Peak**, and **Ember Spire** via the **Sky Dock** or the top **Island** pill. Each island preserves its own buildings, resources, and monsters.
- **Build & Upgrade 9 Isometric Structures**:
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
- **Companion Pets**: Start with a loyal **Sky Pup** that follows you across every island and helps fight monsters, then unlock **Ember Fox** and ranged **Crystal Owl** for stronger attacks and bonus XP.
- **Day / Sunset / Night Cycle & Ambient Effects**: Dynamic sky gradients, lighting tints, drifting clouds, sakura petals, snowflakes, volcanic embers, floating damage/loot numbers, hit flashes, screen shake, haptics, and persistent JSON auto-save with offline passive earnings.

## Build & Test

```bash
./gradlew testDebugUnitTest assembleDebug
```
