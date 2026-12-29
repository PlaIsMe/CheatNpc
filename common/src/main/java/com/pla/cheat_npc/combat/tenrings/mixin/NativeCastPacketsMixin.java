package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.cheat_npc.combat.tenrings.DoomsdayCaster;
import com.pla.cheat_npc.combat.tenrings.DoomsdayPower;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.tenrings.TenRings", remap = false)
abstract class NativeCastPacketsMixin {
    @Inject(method = "send", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$route(ServerPlayer receiver, @Coerce Object packet, CallbackInfo ci) {
        if (receiver instanceof DoomsdayCaster caster) {
            DoomsdayPower.forward(caster, packet);
            ci.cancel();
        }
    }
}
