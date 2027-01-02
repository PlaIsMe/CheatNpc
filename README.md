# Cheat NPC

Cheat NPC adds creative abilities and optional combat integrations to Smart NPC.

## Minecraft 1.21.1

Install the Cheat NPC 2.0.1 jar for your loader alongside Smart NPC 2.0.11 or later. Use Fabric Loader 0.16.14 or later with Fabric API, or NeoForge 21.1.250 or later in the 21.1 series. Limb by Limb 0.4.2 enables NPC grabs, limb tears and splits. Yes Steve Model 2.6.5 for the matching loader and Minecraft version adds support for custom player and NPC models during those actions.

Set the chances in `config/smart_npc/cheat.json` or use Cheat NPC's entry in the NeoForge Mods screen. Operators can use `/smart_npc cheat creative <name> on|off` and, with Limb by Limb installed, `/smart_npc cheat limb <name> <target>`.

Use Java 21 and run `gradlew.bat assemble` to build the Fabric and NeoForge jars. The `delivery_directory` Gradle property controls where the jars are written. Pass `-PcompatRuntime=true` to add Limb by Limb, YSM and Tiny Config to either loader's development runtime.

Ten Rings is disabled on this branch. Its source is retained for later Minecraft versions.

## Limb by Limb visual patch

Cheat NPC creates `config/smart_npc/patch.json` on the client. The `limb_by_limb_patch` setting defaults to `true`.

- Your own first-person grabs use long arms and hold the target farther away.
- Your third-person view and all grabs you watch, including Smart NPC grabs, use short arms.
- Set the patch to `false` to restore the previous behavior and use Limb by Limb's server setting for player grabs.

Open **Visual Patches** from Cheat NPC's config screen on NeoForge. On Fabric, open Cheat NPC's configuration from Mod Menu. Every client chooses its own view.

### Animation compatibility

With Entity Model Features installed, Cheat NPC asks it to use the mob's vanilla model during grabs, while parts are missing and while rendering a corpse. This lets Limb by Limb use the mob's own shape and texture for detached pieces. Punchy Moves yields control of the NPC's pose and facing during the animation. These fixes work independently of the arm-length setting.

## License & Use
GNU GENERAL PUBLIC LICENSE
