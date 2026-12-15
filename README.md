# RailRunner (Fabric, Minecraft 1.21.11)

Client-side module: slowly lays rail ahead of you and drops a minecart on it.
Works ONLY on multiplayer servers you add to its whitelist (Server tab).

## Build
1. Install JDK 21.
2. This zip has no Gradle wrapper. Easiest: generate a blank project at
   https://fabricmc.net/develop/template (Minecraft 1.21.11, Yarn, any package name),
   copy its `gradle/` folder + `gradlew` + `gradlew.bat` into this folder.
   (Or run `gradle wrapper --gradle-version 9.2.1` if you have Gradle installed.)
3. `./gradlew build`  ->  jar in `build/libs/railrunner-1.0.0.jar` (not the -sources one)
4. Put the jar and Fabric API in `.minecraft/mods`.

If versions in gradle.properties are rejected, copy the current ones from
https://fabricmc.net/develop for 1.21.11.

## Use
1. Join your server, press **2**, open the **Server** tab, click **This server**.
2. Put rails (and minecarts) in your hotbar.
3. General tab -> toggle **Module enabled**, then walk forward.
4. Placement tab: delay, distance, minecart frequency, rail type.

Press 2 again (or Esc) to close. Rebind in Options > Controls > RailRunner.
Config: `config/railrunner.json`.
