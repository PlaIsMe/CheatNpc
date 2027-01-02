# Cheat Npc

A Minecraft Mod that adds AI NPCs Play Minecraft Like a Real Player.

## Limb by Limb visual patch

Cheat NPC creates `config/smart_npc/patch.json` on the client. The `limb_by_limb_patch` setting defaults to `true`.

- Your own first-person grabs use long arms and hold the target farther away.
- Your third-person view and all grabs you watch, including Smart NPC grabs, use short arms.
- Set the patch to `false` to restore the previous behavior and use Limb by Limb's server setting for player grabs.

Open **Visual Patches** from Cheat NPC's config screen on Forge. On Fabric, open Cheat NPC's configuration from Mod Menu. Every client chooses its own view.

### Animation compatibility

With Entity Model Features installed, Cheat NPC asks it to use the mob's vanilla model during grabs, while parts are missing and while rendering a corpse. This lets Limb by Limb use the mob's own shape and texture for detached pieces. Punchy Moves yields control of the NPC's pose and facing during the animation. These fixes work independently of the arm-length setting.

## License & Use
GNU GENERAL PUBLIC LICENSE