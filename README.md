# One-Tap Sort — Minecraft 1.21.1

A lightweight, client-side inventory organizer with Fabric, Forge, and NeoForge editions. Press **R** to sort; press **O** or use the Mod Menu Configure button to change sort settings.

## What it sorts

- In the player inventory screen, sorts the **27 main backpack slots** using the configured order (default: displayed item name, then item ID).
- In creative mode, **R sorts the player's main backpack slots**, not the creative item catalogue.
- In a chest or compatible modded container screen, sorts the largest accessible non-player inventory shown by that menu.
- Empty slots are moved to the end; hotbar, armor, offhand, crafting/result slots, and inaccessible slots are left alone.
- Reorders items with ordinary vanilla slot-click interactions; it does not locally rewrite inventory data.

## Sorting options

Open the in-game One-Tap Sort settings with **O**, or use the **Configure** button on One-Tap Sort in Mod Menu (when Mod Menu is installed).

Modes are `name`, `name_desc`, `item_id`, and `count`: ascending display name (default), descending display name, ascending item ID, or larger stacks first. The file is re-read each time you press **R**, so no restart is needed.

This is a conservative client-only mod. It uses ordinary vanilla slot-click interactions; keep the screen open while the click sequence runs. Standard menu-based containers are supported; custom screens with non-standard or server-restricted slots may reject sorting.

## Build


Requires a 64-bit JDK 21 and network access for Gradle/Minecraft dependencies. From this directory:

```text
./gradlew :fabric:build
./gradlew :forge:build
./gradlew :neoforge:build
./gradlew :common:smokeTest
```

Each loader jar is written to that module's `build/libs/`. Install only the jar matching your loader, alongside that loader's required runtime. For Fabric, also install Fabric API. Do not put multiple loader jars in one instance.

## Key behavior
The key mapping is registered as an ordinary Controls binding with **R** as its default. It works only while a handled inventory or container screen is open, to avoid accidentally triggering from gameplay or unrelated screens.
