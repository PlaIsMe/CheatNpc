package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.limb.LimbPresence", remap = false)
abstract class LimbCorpsePresenceMixin {
    @ModifyVariable(method = "isPresent", at = @At("HEAD"), argsOnly = true)
    private static Entity cheatNpc$useCorpseSnapshot(Entity actor) {
        return actor instanceof LivingEntity living ? LimbClientActor.original(living) : actor;
    }
}
