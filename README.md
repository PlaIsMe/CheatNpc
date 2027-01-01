# Cheat NPC

Cheat NPC adds creative abilities and optional combat integrations to Smart NPC.

## Minecraft 1.21.1

Install the Cheat NPC 2.0.0 jar for your loader alongside Smart NPC 2.0.11 or later. Use Fabric Loader 0.16.14 or later with Fabric API, or NeoForge 21.1.250 or later in the 21.1 series. Limb by Limb 0.4.2 enables NPC grabs, limb tears and splits. Yes Steve Model 2.6.5 for the matching loader and Minecraft version adds support for custom player and NPC models during those actions.

Set the chances in `config/smart_npc/cheat.json` or use Cheat NPC's entry in the NeoForge Mods screen. Operators can use `/smart_npc cheat creative <name> on|off` and, with Limb by Limb installed, `/smart_npc cheat limb <name> <target>`.

Use Java 21 and run `gradlew.bat assemble` to build the Fabric and NeoForge jars. The `delivery_directory` Gradle property controls where the jars are written. Pass `-PcompatRuntime=true` to add Limb by Limb, YSM and Tiny Config to either loader's development runtime.

Ten Rings is disabled on this branch. Its source is retained for later Minecraft versions.

## License & Use
GNU GENERAL PUBLIC LICENSE
