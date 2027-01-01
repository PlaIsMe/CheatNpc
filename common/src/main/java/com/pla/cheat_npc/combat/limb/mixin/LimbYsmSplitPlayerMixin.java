package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"com.elfmcys.yesstevemodel.O0oOOo00o0oooOo0OoO0OOo0",
        "com.elfmcys.yesstevemodel.O000o000oO0O0OOO0oOO000O"}, remap = false)
abstract class LimbYsmSplitPlayerMixin {
    // YSM intercepts players separately from its generic entity rendering hook.
    // Let the ordinary player renderer reach Limb by Limb's split submission.
    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo(Lnet/minecraftforge/client/event/RenderPlayerEvent$Pre;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$forgeSplit(CallbackInfo ci) {
        if (LimbYsmPieces.useSplitPlayer()) ci.cancel();
    }

    @Inject(method = "OoOo0OooO0OOO0Oo00000o00(Lnet/minecraft/class_1657;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$fabricSplit(CallbackInfoReturnable<Boolean> result) {
        if (LimbYsmPieces.useSplitPlayer()) result.setReturnValue(false);
    }
}
