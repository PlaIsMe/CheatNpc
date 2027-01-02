# Cheat NPC

Cheat NPC adds creative abilities and optional combat integrations to Smart NPC.

## Minecraft 26.3

Install Cheat NPC 3.0.1 and Smart NPC 3.0.11 on the server and clients. Use Java 25 and either Fabric Loader 0.19.5 or newer with Fabric API, or NeoForge 26.3.0.101 or newer for Minecraft 26.3.

- [Limb by Limb 0.4.2](https://www.curseforge.com/minecraft/mc-mods/limb-by-limb) enables NPC grabs, limb tears and splits. Players, player NPCs and supported mobs can be targets.
- [Ten Rings ? Doomsday 0.18.0](https://www.curseforge.com/minecraft/mc-mods/ten-rings) enables NPC casts. Select **OpenGL** in Video Settings and restart Minecraft to see the effects. Press Esc to leave the cinematic or V to switch views. Client preferences are in `config/tenrings-client.properties`.

## Configuration

Edit `config/smart_npc/cheat.json` or open Cheat NPC's config screen in the NeoForge Mods menu. On a dedicated server, edit the server's file. The game checks for changes every 40 ticks.

| Setting | Default | When it applies |
| --- | --- | --- |
| `creative_chance` | 0.1 | Once per NPC. Creative NPCs fly, throw gifts, equip random gear and place blocks. |
| `ten_rings_chance` | 0.1 | Once per eligible NPC. NPCs carrying rings can cast in combat with a five-minute cooldown. |
| `limb_by_limb_chance` | 0.1 | Each combat attempt after a 30?45 second cooldown. A hold can continue with 50%, 20% and 10% chances. |

Use values from 0 to 1. Existing assignments remain when changing a one-time chance. Cautious NPCs skip automatic combat abilities.

## Operator commands

- `/smart_npc cheat creative <name> on|off`
- `/smart_npc cheat limb <name> <target>` accepts player and NPC names or selectors such as `@e[type=minecraft:creeper]`.
- `/smart_npc cheat ten_ring <name> preview` shows the cinematic without damage. Run it as a player within 64 blocks of the NPC.
- `/smart_npc cheat ten_ring <name> cast` damages entities and terrain. Omitting the last argument also casts for real.

Combat commands appear when their matching mod version is installed.

## Building

Run `gradlew.bat assemble` with Java 25 to build Fabric and NeoForge. The `delivery_directory` Gradle property controls where the jars are written. Use `-PcompatRuntime=true` to include both optional combat mods in development runs.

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
