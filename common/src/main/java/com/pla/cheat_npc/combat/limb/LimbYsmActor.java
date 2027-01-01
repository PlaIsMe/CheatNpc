package com.pla.cheat_npc.combat.limb;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pla.cheat_npc.combat.limb.mixin.NpcYsmRendererAccess;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;

public final class LimbYsmActor {
    private LimbYsmActor() {}

    static void capture(PlayerNpcEntity npc, MultiBufferSource buffers) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(npc) instanceof NpcYsmRendererAccess renderer) {
            renderer.cheatNpc$ysm().render(npc, npc.getYRot(), Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true), new PoseStack(), buffers, 0xF000F0);
        }
    }

    public static boolean render(EntityRenderDispatcher dispatcher, PlayerNpcEntity npc, AbstractClientPlayer actor,
                                 double x, double y, double z, float yaw, float partialTick, PoseStack poses,
                                 MultiBufferSource buffers, int light) {
        if (!npc.isYsmActive() || !(dispatcher.getRenderer(npc) instanceof NpcYsmRendererAccess renderer)) return false;
        try (LimbYsmPose animation = LimbYsmPose.sample(actor, npc, partialTick)) {
            if (animation == null) return false;
            float bodyYaw = Mth.rotLerp(partialTick, npc.yBodyRotO, npc.yBodyRot);
            float lift = animation.heldWeight > 0 ? LimbYsmPieces.heldLift(npc) * animation.heldWeight : 0;
            poses.pushPose();
            try {
                poses.translate(x + animation.offset.x, y + animation.offset.y + lift, z + animation.offset.z);
                poses.mulPose(Axis.YP.rotationDegrees(180.0F - animation.yaw));
                poses.mulPose(animation.tilt);
                poses.mulPose(Axis.YP.rotationDegrees(bodyYaw - 180.0F));
                return renderer.cheatNpc$ysm().render(npc, yaw, partialTick, poses, buffers, light);
            } finally {
                poses.popPose();
            }
        }
    }
}
