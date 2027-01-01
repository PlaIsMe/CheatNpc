package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemInHandRenderer.class)
abstract class LimbFirstPersonItemsMixin {
    // A HEAD injection can run after Punchy has already submitted its hand geometry.
    @WrapMethod(method = "renderHandsWithItems")
    private void cheatNpc$hideDuplicateHands(float partialTick, PoseStack poses, MultiBufferSource.BufferSource buffers,
                                             LocalPlayer player, int light, Operation<Void> original) {
        if (!LimbYsmPieces.handsDrawn()) original.call(partialTick, poses, buffers, player, light);
    }
}
