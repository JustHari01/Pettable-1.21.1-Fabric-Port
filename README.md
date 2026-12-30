# Pettable (UNOFFICIAL)

Look at a friendly creature with an empty main hand and press Y to pet it. Hold the key to repeat after the cooldown. Petting your own tamed animal restores one heart to each of you by default. Watch out for puffed-up pufferfish!

The server checks reach, line of sight, cooldown and target eligibility. Configure healing, player petting and the cooldown in the Pettable configuration. The default cooldown is 30 ticks.

Install on both the client and server with Minecraft 1.21.1, Java 21, Fabric Loader 0.16.14+, Fabric API and MidnightLib 1.7.5 or newer for 1.21.1. Mod Menu is optional.

This alpha was tested on an isolated server with a simulated player and wolf. Client checks covered HUD integration at class load and packet encoding. Live multiplayer, rendered effects and the settings screen remain untested.

Unofficial MIT port of [Pettable by Ellivers](https://www.curseforge.com/minecraft/mc-mods/pettable). [Original source](https://github.com/Ellivers/Pettable/tree/f9e07fae1931112c72e8c6ac9f5f56dc50e5d1cd) and [Fabric 1.21.1 port](https://github.com/JustHari01/Pettable-1.21.1-Fabric-Port).

Use JDK 21, Python 3 and Gradle 8.14.3. Run `python fetch-dependency.py` to download and verify MidnightLib. Run `gradle -b check.gradle clean runClient` for the prelaunch checks. In an isolated test environment after accepting the Minecraft EULA, run `gradle -b server.gradle clean runServer` and check the log for PASS and errors. Build releases with `gradle clean build`.

AI tools assisted with porting, testing, icon preparation and documentation.
