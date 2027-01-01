package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class LimbSplitBaseMixin {
    // Stumps.submit has already drawn the complete YSM body at this point.
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    private void cheatNpc$skipDuplicateLimbs(EntityModel<?> model, PoseStack poses, VertexConsumer buffer, int light, int overlay,
                                             float red, float green, float blue, float alpha, Operation<Void> original) {
        if (model instanceof PlayerModel<?> && LimbYsmPieces.splitDrawn()) return;
        original.call(model, poses, buffer, light, overlay, red, green, blue, alpha);
    }

    // Full-size vanilla equipment would float above a compact YSM victim, and
    // Limb by Limb would then copy that equipment to the released halves.
    @WrapWithCondition(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"))
    private boolean cheatNpc$equipmentFits(RenderLayer<?, ?> layer, PoseStack poses, MultiBufferSource buffers, int light, Entity entity,
                                          float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        return !(entity instanceof Player player) || !(layer instanceof HumanoidArmorLayer || layer instanceof ItemInHandLayer)
                || !LimbYsmPieces.compactSplit(player);
    }
}
