package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.gore.SeveredLimbDrawing", remap = false)
abstract class LimbYsmSeveredMixin {
    @Unique private static boolean cheatNpc$skinReplaced;

    @Inject(method = "draw", at = @At("HEAD"), require = 0)
    private static void cheatNpc$drawYsm(@Coerce Object piece, int light, PoseStack poses, @Coerce Object target, CallbackInfo callback) {
        cheatNpc$skinReplaced = LimbYsmPieces.drawLimb(piece, poses, target, light);
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lfr/limbbylimb/client/gore/TornMesh;quads(Lfr/limbbylimb/client/gore/TornMesh$Layer;)Ljava/util/List;"), require = 0)
    private static List<?> cheatNpc$skin(@Coerce Object mesh, @Coerce Object layer, Operation<List<?>> original) {
        if (cheatNpc$skinReplaced && layer instanceof Enum<?> part && (part.name().equals("SKIN") || part.name().equals("SLEEVE"))) return List.of();
        return original.call(mesh, layer);
    }
}
