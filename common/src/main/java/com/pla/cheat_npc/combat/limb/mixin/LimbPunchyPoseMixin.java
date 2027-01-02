package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "punchymoves.client.PlayerAnimationEngine", remap = false)
abstract class LimbPunchyPoseMixin {
    // The temporary NPC player already has a full pose from Limb by Limb.
    @Inject(method = "preparePlayer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$nativeGrabPose(AbstractClientPlayer player, CallbackInfoReturnable<Object> cir) {
        if (LimbClientActor.isDisplay(player) && LimbClientActor.hasScene(player)) cir.setReturnValue(null);
    }
}
