package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.cheat_npc.combat.tenrings.DoomsdayPower;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.tenrings.Collapse", remap = false)
abstract class NativeCollapseMixin {
    @Inject(method = "cancel", at = @At("HEAD"), cancellable = true)
    private static void cheatNpc$cancel(ServerPlayer player, long id, CallbackInfo ci) {
        if (DoomsdayPower.cancelFromViewer(player, id)) ci.cancel();
    }
}
