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
    private static final String NAMED = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;";
    private static final String FORGE = "Lnet/minecraft/client/multiplayer/ClientLevel;m_6815_(I)Lnet/minecraft/world/entity/Entity;";
    private static final String FABRIC = "Lnet/minecraft/class_638;method_8469(I)Lnet/minecraft/class_1297;";

    @ModifyExpressionValue(method = {"onState", "release", "tick", "asHeld"}, at = {
            @At(value = "INVOKE", target = NAMED, ordinal = 0, remap = false),
            @At(value = "INVOKE", target = FORGE, ordinal = 0, remap = false),
            @At(value = "INVOKE", target = FABRIC, ordinal = 0, remap = false)
    }, require = 0)
    private static Entity cheatNpc$grabber(Entity entity) {
        return LimbClientActor.grabber(entity);
    }

    @ModifyExpressionValue(method = "handOver", at = {
            @At(value = "INVOKE", target = NAMED, ordinal = 1, remap = false),
            @At(value = "INVOKE", target = FORGE, ordinal = 1, remap = false),
            @At(value = "INVOKE", target = FABRIC, ordinal = 1, remap = false)
    }, require = 0)
    private static Entity cheatNpc$limbHandOver(Entity entity) {
        return LimbClientActor.grabber(entity);
    }
}
