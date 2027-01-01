package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbGrabber;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "fr.limbbylimb.network.ModNetwork", remap = false)
abstract class LimbNetworkMixin {
    @Inject(method = "sendToPlayer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$skipDetachedPlayer(ServerPlayer player, @Coerce Object payload, CallbackInfo ci) {
        if (player instanceof LimbGrabber) ci.cancel();
    }
}
