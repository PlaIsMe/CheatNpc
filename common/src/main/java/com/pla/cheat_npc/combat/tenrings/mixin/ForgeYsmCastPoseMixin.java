package com.pla.cheat_npc.combat.tenrings.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pla.cheat_npc.combat.limb.LimbYsmPose;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import com.pla.cheat_npc.combat.tenrings.DoomsdayYsmPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.joml.Matrix4f;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.ooOOo000OOO0ooO0oo0ooooO", remap = false)
abstract class ForgeYsmCastPoseMixin {
    @ModifyVariable(method = "Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/elfmcys/yesstevemodel/OOoOoooOOooO0o0000o0O0o0;[F[FIIIIFFFF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static PoseStack.Pose cheatNpc$alignPlayer(PoseStack.Pose pose) {
        return LimbYsmPose.alignPlayer(pose);
    }

    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getProjectionMatrix()Lorg/joml/Matrix4f;"), cancellable = true)
    private static void cheatNpc$castPose(VertexConsumer vertices, PoseStack.Pose pose, @Coerce Object definition,
                                         float[] transforms, float[] other, int mode, int layer, int light, int overlay,
                                         float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (LimbYsmPieces.building()) return;
        LimbYsmPieces.capture(vertices, pose, definition, transforms, other, mode, layer);
        if (LimbYsmPose.drawFirstPersonArmsOnly()) {
            ci.cancel();
            return;
        }
        DoomsdayYsmPose.apply(definition, transforms);
        LimbYsmPose.apply(definition, transforms);
    }

    @ModifyArg(method = "Oo0Oo0o00O00Oo0OOoOOoooo", at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/ooOOo000OOO0ooO0oo0ooooO;Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lorg/joml/Matrix4f;ZLcom/elfmcys/yesstevemodel/OOoOoooOOooO0o0000o0O0o0;[F[FIIIIFFFFZ)V"), index = 3, require = 0)
    private static boolean cheatNpc$pieceVertices(boolean compatibility) {
        return compatibility || LimbYsmPieces.needsCompatibilityPass() || LimbYsmPose.active();
    }

    @ModifyArg(method = "Oo0Oo0o00O00Oo0OOoOOoooo", at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/ooOOo000OOO0ooO0oo0ooooO;Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lorg/joml/Matrix4f;ZLcom/elfmcys/yesstevemodel/OOoOoooOOooO0o0000o0O0o0;[F[FIIIIFFFFZ)V"), index = 2, require = 0)
    private static Matrix4f cheatNpc$pieceProjection(Matrix4f projection) {
        return LimbYsmPieces.sampleProjection(projection);
    }
}
