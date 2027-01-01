package com.pla.cheat_npc.combat.limb.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbYsmActor;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import com.pla.cheat_npc.combat.limb.LimbYsmPose;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderDispatcher.class, priority = 1200)
abstract class LimbActorRenderMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <T extends Entity> void cheatNpc$renderGrabber(T entity, double x, double y, double z, float yaw, float partialTick,
                                                          PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity instanceof PlayerNpcEntity && LimbClientActor.splitRemains(entity)) {
            ci.cancel();
            return;
        }
        var actor = LimbClientActor.posed(entity);
        if (actor == null) return;
        EntityRenderDispatcher dispatcher = (EntityRenderDispatcher) (Object) this;
        if (!(entity instanceof PlayerNpcEntity npc) || LimbClientActor.isSplitting(entity)
                || !LimbYsmActor.render(dispatcher, npc, actor, x, y, z, yaw, partialTick, pose, buffers, light)) {
            dispatcher.render(actor, x, y, z, yaw, partialTick, pose, buffers, light);
        }
        ci.cancel();
    }

    @WrapMethod(method = "render")
    private <T extends Entity> void cheatNpc$poseYsmPlayer(T entity, double x, double y, double z, float yaw, float partialTick,
                                                           PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> original) {
        try (var draw = LimbYsmPieces.track(entity);
             var animation = entity instanceof AbstractClientPlayer player && !LimbClientActor.isDisplay(player) && LimbClientActor.hasScene(player)
                     ? LimbYsmPose.sample(player, partialTick) : null) {
            original.call(entity, x, y, z, yaw, partialTick, pose, LimbYsmPieces.trackBuffers(draw, buffers), light);
            if (animation != null && LimbYsmPose.drawFirstPersonArmsOnly()) {
                LimbYsmPieces.drawHands(entity, animation, x, y, z, partialTick, pose, buffers, light);
            }
        }
    }
}
