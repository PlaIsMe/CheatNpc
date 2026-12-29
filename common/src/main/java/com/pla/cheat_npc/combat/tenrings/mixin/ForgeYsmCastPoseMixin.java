package com.pla.cheat_npc.combat.tenrings.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pla.cheat_npc.combat.tenrings.DoomsdayYsmPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.ooOOo000OOO0ooO0oo0ooooO", remap = false)
abstract class ForgeYsmCastPoseMixin {
    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getProjectionMatrix()Lorg/joml/Matrix4f;"))
    private static void cheatNpc$castPose(VertexConsumer vertices, PoseStack.Pose pose, @Coerce Object definition,
                                         float[] transforms, float[] other, int mode, int layer, int light, int overlay,
                                         float red, float green, float blue, float alpha, CallbackInfo ci) {
        DoomsdayYsmPose.apply(definition, transforms);
    }
}
