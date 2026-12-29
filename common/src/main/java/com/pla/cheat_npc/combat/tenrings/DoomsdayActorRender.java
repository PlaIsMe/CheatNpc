package com.pla.cheat_npc.combat.tenrings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.client.compat.YesSteveModelClientCompat;
import com.pla.smart_npc.client.gui.SmartNpcInspectorOverlay;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

public final class DoomsdayActorRender {
    private static boolean failedWorld;

    private DoomsdayActorRender() {}

    public static boolean world(PlayerNpcEntity npc, YesSteveModelClientCompat ysm, PoseStack poses, MultiBufferSource buffers, int light, float partial) {
        if (SmartNpcInspectorOverlay.shouldRenderInspectatorCameraTargetBody(npc)) return false;
        DoomsdayClientCast binding = DoomsdayClientCast.get();
        if (binding == null || failedWorld) return false;
        try {
            DoomsdayClientCast.Frame frame = binding.forNpc(npc);
            if (frame == null) return false;
            if (npc.isYsmActive() && renderYsm(ysm, npc, binding, frame.motionFrame(), frame.yaw(), partial, poses, buffers, light)) {
                return true;
            }
            return binding.renderVanilla(npc, frame, poses, buffers, light, partial);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            failedWorld = true;
            CheatNpc.LOGGER.warn("Could not draw Doomsday's Smart NPC world pose", error);
            return false;
        }
    }

    static boolean renderYsm(YesSteveModelClientCompat ysm, PlayerNpcEntity npc, DoomsdayClientCast binding,
                                     float motionFrame, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light)
            throws ReflectiveOperationException {
        // The display renderer turns by the proxy's body yaw. Align that yaw to the native cast without changing the entity.
        float bodyYaw = Mth.rotLerp(partial, npc.yBodyRotO, npc.yBodyRot);
        poses.pushPose();
        try (DoomsdayYsmPose pose = new DoomsdayYsmPose(binding.joints(motionFrame))) {
            poses.mulPose(Axis.YP.rotationDegrees(bodyYaw - yaw));
            return ysm.render(npc, yaw, partial, poses, buffers, light);
        } finally {
            poses.popPose();
        }
    }
}
