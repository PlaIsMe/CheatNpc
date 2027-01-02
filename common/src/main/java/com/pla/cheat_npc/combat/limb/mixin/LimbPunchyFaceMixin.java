package com.pla.cheat_npc.combat.limb.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "punchymoves.client.face.FaceLayer", remap = false)
abstract class LimbPunchyFaceMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cheatNpc$hideOwnFace(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                                      float yaw, float pitch, CallbackInfo ci) {
        if (LimbClientActor.isFirstPersonBody(state)) ci.cancel();
    }
}
