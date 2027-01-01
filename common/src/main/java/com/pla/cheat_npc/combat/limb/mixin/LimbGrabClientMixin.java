package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbShortArms;
import com.pla.cheat_npc.config.PatchConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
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

    private static final String FEET = "Lfr/limbbylimb/grab/GrabGeometry;heldFeet(";
    private static final String FEET_NAMED = FEET + "Lnet/minecraft/world/phys/Vec3;FFLnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/Vec3;";
    private static final String FEET_FABRIC = FEET + "Lnet/minecraft/class_243;FFLnet/minecraft/class_1297;)Lnet/minecraft/class_243;";

    @WrapOperation(method = "onState", at = {
            @At(value = "INVOKE", target = FEET_NAMED),
            @At(value = "INVOKE", target = FEET_FABRIC)
    })
    private static Vec3 cheatNpc$liftFeet(Vec3 feet, float yaw, float scale, Entity held, Operation<Vec3> original, @Local Player grabber) {
        if (!PatchConfig.limbByLimb()) return original.call(feet, yaw, scale, held);
        Boolean previous = LimbShortArms.setView(LimbClientActor.firstPersonGrab(grabber));
        try {
            return original.call(feet, yaw, scale, held);
        } finally {
            LimbShortArms.setView(previous);
        }
    }

    @WrapOperation(method = "release", at = {
            @At(value = "INVOKE", target = FEET_NAMED),
            @At(value = "INVOKE", target = FEET_FABRIC)
    })
    private static Vec3 cheatNpc$releaseFeet(Vec3 feet, float yaw, float scale, Entity held, Operation<Vec3> original) {
        // Ease from the rendered hold to the real rider position.
        return PatchConfig.limbByLimb() && held != null ? held.position() : original.call(feet, yaw, scale, held);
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
