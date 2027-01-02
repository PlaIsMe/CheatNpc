package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.gore.ModelShapes", remap = false)
abstract class LimbMobShapeMixin {
    // EMF reuses the same head when switching back to vanilla. A previous
    // failed read must not permanently send its pieces to the player fallback.
    @WrapOperation(method = "of", at = @At(value = "INVOKE", target = "Ljava/util/Map;containsKey(Ljava/lang/Object;)Z"), require = 0)
    private static boolean cheatNpc$retryRestoredShape(Map<?, ?> shapeless, Object key, Operation<Boolean> original) {
        if (!original.call(shapeless, key)) return false;
        return !(key instanceof ModelPart head && !head.isEmpty() && head.getClass().getName().startsWith("traben.entity_model_features."));
    }
}
