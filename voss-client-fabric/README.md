# VOSS Client — Fabric 1.21.11 (source project)

This is a Fabric client-mod project targeting Minecraft Java 1.21.11 and Java 21.

## Included in this source build

- F6 opens/closes the black-and-purple VOSS menu.
- ESP tab: separate Ore ESP and Block ESP toggles, ore-name search, and a searchable selector populated from the Minecraft block registry.
- Left-click toggles multiple selections; right-click selects only one block in the chosen list.
- Alerts tab: configurable staff-username watchlist, alert radius, enabled toggle, and recent alert history.
- Settings are saved to `.minecraft/config/voss-client.properties`.

## Admin-alert limitation

Minecraft does not provide a universal client-visible admin/staff role. Alerts are therefore based only on usernames the player manually enters in the watchlist. This cannot identify unknown staff automatically and does not bypass server permissions or moderation.

## Important feature status

This starter project currently implements the menu, searchable registry selectors, saved selections, and watchlist alerts. It does **not yet render 3D ore/block ESP outlines in the world**; the ESP switches currently store the requested settings only. It is not the completed feature set shown in the earlier concept images.

## Build on Windows

1. Install JDK 21.
2. Extract this folder.
3. Double-click `build.bat`. It downloads Gradle and Fabric/Minecraft build dependencies, then compiles the project.
4. The output JAR, if the build succeeds, will be at `build\libs\voss-client-1.0.0.jar`.
5. Install Fabric Loader for Minecraft 1.21.11 and Fabric API `0.141.7+1.21.11`.
6. Copy the generated JAR into `.minecraft\mods`.

The build could not be run in the current environment because it has no network access to download Gradle and Fabric dependencies. The source has therefore not been compile-tested here.
