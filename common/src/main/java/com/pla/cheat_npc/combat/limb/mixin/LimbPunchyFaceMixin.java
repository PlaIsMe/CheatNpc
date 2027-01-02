package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "punchymoves.client.face.FaceLayer", remap = false)
abstract class LimbPunchyFaceMixin {
    // The expression layer draws independently of the hidden vanilla head.
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void cheatNpc$hideOwnFace(CallbackInfo ci) {
        if (LimbClientActor.isFirstPersonBody()) ci.cancel();
    }
}
