package com.pla.cheat_npc.neoforge.mixin;

import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.O0ooo0O0oOo0oooo0O00O00o", remap = false)
abstract class LimbYsmSplitPlayerMixin {
    // YSM intercepts players separately from its generic entity rendering hook.
    // Let the ordinary player renderer reach Limb by Limb's split submission.
    @Inject(method = "oOo0OO0O0o000OO0O000oo0o(Lnet/neoforged/neoforge/client/event/RenderPlayerEvent$Pre;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$split(CallbackInfo ci) {
        if (LimbYsmPieces.useSplitPlayer()) ci.cancel();
    }

}
