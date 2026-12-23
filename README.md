# Remove Crafting Recipes

Disable and restore Minecraft Java recipes with operator commands. Supports **26.3, 26.4 and 26.4.1** on **Fabric or NeoForge**.

## Install

1. [Download one JAR](https://github.com/theorjarvis-art/Remove-crafting-recipes/releases) matching your exact Minecraft version and loader.
2. Put it in the server's `mods` folder and restart. For single-player, use your instance's `mods` folder and enable cheats. Use Java 25. Fabric API is not required.
3. Run `/recipes help` as an operator (permission level 2 or higher). In the server console, omit the `/`.

## Block Netherite upgrades

```mcfunction
/recipes disablegroup netherite
```

This disables every currently loaded `minecraft:netherite_*_smithing` recipe, including swords, tools, spears, player armour, horse armour and nautilus armour. Ingots, blocks and upgrade template duplication stay available. To restore all those upgrades, run `/recipes enablegroup netherite`. This also restores any matching IDs you disabled individually.

For just the sword, use `/recipes disable minecraft:netherite_sword_smithing` or `/recipes disableitem minecraft:netherite_sword`. Press Tab to find IDs.

| Command | Effect |
| --- | --- |
| `/recipes disable <recipe>` | Block one active recipe by ID. |
| `/recipes enable <recipe>` | Restore one disabled ID. |
| `/recipes disableitem <item>` | Block current recipes listing this item as a displayed output. |
| `/recipes disablegroup netherite` | Block vanilla Netherite upgrades. |
| `/recipes enablegroup netherite` | Restore vanilla Netherite upgrades. |
| `/recipes list` | Show disabled IDs. |
| `/recipes reset` | Clear the entire disabled list. |
| `/recipes reload` | Apply manual changes to the configuration. |
| `/recipes help` | Show command usage. |

## How settings work

The mod saves recipe IDs in `config/remove-crafting-recipes.txt`, one per line. Settings apply to all worlds using that server or game instance. Changes trigger a data pack reload, which can briefly pause the game. Wait for confirmation before making another change. Close and reopen any crafting screens after a reload. If a reload fails, fix the reported problem and run `/recipes reload`.

The filter covers Minecraft's recipe manager, including crafting, smithing, cooking, stonecutting and modded recipes registered there. For dynamic recipes without a displayed result, use the recipe ID directly. Run the item or group command again after adding new recipes. Existing items, loot, trades, and mods with independent crafting systems are unaffected.

## Build and test

Run `python3 build.py` with Python 3.10+, JDK 25 and internet access. It downloads the official Minecraft server bundles and compile dependencies, then creates six JARs under `build/libs`. No game classes are distributed.

For Linux smoke tests, prepare disposable server installations under a scratch directory: `<version>/fabric.jar` (Fabric server launcher with `server.jar`) and `<version>/neo/run.sh` (NeoForge server installation). Run `python3 tests/smoke.py /path/to/scratch`. The tests use temporary instrumented copies of the mods to validate command registration and recipe filtering during bootstrap. They do not run a live world.
