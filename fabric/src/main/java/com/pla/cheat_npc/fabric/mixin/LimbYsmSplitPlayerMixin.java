package com.pla.cheat_npc.fabric.mixin;

import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.Oo0oo0O0000OO00OOooOooO0", remap = false)
abstract class LimbYsmSplitPlayerMixin {
    @Inject(method = {
            "OO0ooo0OooOoO0OoO0ooOO0o(Lnet/minecraft/class_1657;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)Z",
            "OO0ooo0OooOoO0OoO0ooOO0o(Lnet/minecraft/world/entity/player/Player;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)Z"
    }, at = @At("HEAD"), cancellable = true)
    private static void cheatNpc$split(CallbackInfoReturnable<Boolean> result) {
        if (LimbYsmPieces.useSplitPlayer()) result.setReturnValue(false);
    }
}
