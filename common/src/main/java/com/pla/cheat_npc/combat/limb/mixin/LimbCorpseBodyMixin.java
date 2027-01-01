package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.corpse.DrawnBody", remap = false)
abstract class LimbCorpseBodyMixin {
    @ModifyVariable(method = "begin", at = @At("HEAD"), argsOnly = true)
    private LivingEntity cheatNpc$useTrackedNpc(LivingEntity actor) {
        return LimbClientActor.original(actor);
    }
}
