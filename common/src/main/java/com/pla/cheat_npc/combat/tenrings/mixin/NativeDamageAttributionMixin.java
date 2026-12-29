package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.cheat_npc.combat.tenrings.DoomsdayCaster;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DamageSources.class)
abstract class NativeDamageAttributionMixin {
    @Shadow public abstract DamageSource mobAttack(net.minecraft.world.entity.LivingEntity entity);

    @Inject(method = "playerAttack", at = @At("HEAD"), cancellable = true)
    private void cheatNpc$attribute(Player player, CallbackInfoReturnable<DamageSource> cir) {
        if (player instanceof DoomsdayCaster caster) cir.setReturnValue(mobAttack(caster.npc()));
    }
}
