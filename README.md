# Additional Inventory

Tired of dumping loot into chests because your inventory is full? **Additional Inventory** adds two extra rows — **18 slots** — to your inventory, both in your survival inventory and in chest/generic container screens.

## Features

- **18 extra slots in the survival inventory** — two full rows rendered directly below the hotbar, integrated seamlessly into the vanilla GUI.
- **Extra rows in container screens too** — open a chest, barrel, shulker box, or other generic container and the extra rows appear below the container contents, so you can sort and stash on the spot.
- **Full shift-click support** — quick-move works with the extra rows. When a container is full, shift-clicking stacks from your inventory spills them into the extra rows instead of leaving them behind.
- **Lightweight** — pure mixins, no added items, blocks, or content, and no configuration files.

## Compatibility

- Minecraft **1.21.11** (Fabric)
- Fabric Loader **0.19.3+**
- **Fabric API required**
- **Multiplayer: install on client and server.** The extra slots are part of the player's inventory data, so the server needs the mod to hold and synchronize them.

## Known limitations

- Furnace, blast furnace, and smoker screens are not extended (yet).
- Shift-clicking items *out of* a container fills the extra rows first. This is a deliberate priority change so the bonus storage gets used before vanilla slots.

## Installation

1. Install Fabric Loader and Fabric API for Minecraft 1.21.11.
2. Drop the `additional_inventory-1.0.0.jar` into your `mods` folder.
3. Launch and play — there is nothing to configure.

## Building from source

Requires Java 21. The Gradle wrapper is included:

```
.\gradlew.bat build
```

The mod jar is produced in `build/libs/`.

License: MIT