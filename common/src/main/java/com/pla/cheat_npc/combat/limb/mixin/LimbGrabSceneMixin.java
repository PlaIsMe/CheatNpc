package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbShortArms;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.grab.GrabScene", remap = false)
abstract class LimbGrabSceneMixin {
    @Inject(method = "compute", at = @At("HEAD"), require = 0)
    private static void cheatNpc$beginShortArms(@Coerce Object hold, Player grabber, LivingEntity held, float partialTick, CallbackInfoReturnable<Object> cir) {
        if (LimbClientActor.isDisplay(grabber)) LimbShortArms.begin(held == null ? null : LimbClientActor.original(held));
    }

    @Inject(method = "compute", at = @At("RETURN"), require = 0)
    private static void cheatNpc$endShortArms(@Coerce Object hold, Player grabber, LivingEntity held, float partialTick, CallbackInfoReturnable<Object> cir) {
        if (LimbClientActor.isDisplay(grabber)) LimbShortArms.end();
    }
}
