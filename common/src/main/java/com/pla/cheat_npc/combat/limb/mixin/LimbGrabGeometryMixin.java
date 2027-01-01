package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbShortArms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "fr.limbbylimb.grab.GrabGeometry", remap = false)
abstract class LimbGrabGeometryMixin {
    @Shadow private static boolean longArms;

    @Inject(method = "longArms", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$shortArms(CallbackInfoReturnable<Boolean> cir) {
        if (LimbShortArms.active()) cir.setReturnValue(false);
    }

    @Redirect(method = {"holdHeight", "holdForward"}, at = @At(value = "FIELD", target = "Lfr/limbbylimb/grab/GrabGeometry;longArms:Z"), require = 0)
    private static boolean cheatNpc$shortHold() {
        return longArms && !LimbShortArms.active();
    }
}
