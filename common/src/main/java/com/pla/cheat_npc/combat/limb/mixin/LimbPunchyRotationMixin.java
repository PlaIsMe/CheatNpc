package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "punchymoves.client.render.AvatarRenderStateTracker", remap = false)
abstract class LimbPunchyRotationMixin {
    // Punchy's renderer otherwise substitutes its locomotion yaw after the grab turn.
    @ModifyReturnValue(method = "get", at = @At("RETURN"), require = 0)
    private static AbstractClientPlayer cheatNpc$nativeGrabTurn(AbstractClientPlayer player) {
        return (LimbClientActor.isDisplay(player) && LimbClientActor.hasScene(player)) ? null : player;
    }
}
