package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.grab.GrabClient", remap = false)
abstract class LimbGrabClientMixin {
    private static final String GET_ENTITY = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;";

    @ModifyExpressionValue(method = {"onState", "release", "tick", "asHeld"}, at = @At(value = "INVOKE", target = GET_ENTITY, ordinal = 0))
    private static Entity cheatNpc$grabber(Entity entity) {
        return LimbClientActor.grabber(entity);
    }

    @ModifyExpressionValue(method = "handOver", at = @At(value = "INVOKE", target = GET_ENTITY, ordinal = 1))
    private static Entity cheatNpc$limbHandOver(Entity entity) {
        return LimbClientActor.grabber(entity);
    }
}
