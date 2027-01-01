package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.util.List;
import java.util.UUID;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.gore.HeadRenderer", remap = false)
abstract class LimbYsmHeadMixin {
    @Unique private static Object cheatNpc$head;
    @Unique private static boolean cheatNpc$skinReplaced;

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lfr/limbbylimb/client/gore/Decapitations$DrawnHead;owner()Ljava/util/UUID;", ordinal = 0), require = 0)
    private static UUID cheatNpc$headOwner(@Coerce Object head, Operation<UUID> original) {
        cheatNpc$head = head;
        cheatNpc$skinReplaced = false;
        return original.call(head);
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lfr/limbbylimb/client/gore/TornMesh;quads(Lfr/limbbylimb/client/gore/TornMesh$Layer;)Ljava/util/List;"), require = 0)
    private static List<?> cheatNpc$skin(@Coerce Object mesh, @Coerce Object layer, Operation<List<?>> original,
                                         @Coerce Object target, PoseStack poses, Vec3 camera, float partialTick, @Local(ordinal = 2) int light) {
        if (layer instanceof Enum<?> part) {
            if (part.name().equals("SKIN")) cheatNpc$skinReplaced = LimbYsmPieces.drawHead(cheatNpc$head, mesh, poses, target, light);
            if (cheatNpc$skinReplaced && (part.name().equals("SKIN") || part.name().equals("SLEEVE"))) return List.of();
        }
        return original.call(mesh, layer);
    }
}
