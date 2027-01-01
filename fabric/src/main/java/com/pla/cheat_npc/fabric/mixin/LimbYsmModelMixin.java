package com.pla.cheat_npc.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pla.cheat_npc.combat.limb.LimbYsmPose;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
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
@Mixin(targets = "com.elfmcys.yesstevemodel.o0oOOOOooOOo0OOo00oo00O0", remap = false)
abstract class LimbYsmModelMixin {
    private static final String RENDER = "OO0ooo0OooOoO0OoO0ooOO0o(";
    private static final String VERTICES = "Lnet/minecraft/class_4588;Lnet/minecraft/class_4587$class_4665;";
    private static final String NAMED_VERTICES = "Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;";
    private static final String MODEL = "Lcom/elfmcys/yesstevemodel/OOO0o0oOO00oO0ooO0OoO0oO;[F[FIIIIFFFF";
    private static final String OWNER = "Lcom/elfmcys/yesstevemodel/o0oOOOOooOOo0OOo00oo00O0;";
    private static final String DRAW = OWNER + RENDER + VERTICES + "Lorg/joml/Matrix4f;Z" + MODEL + "Z)V";
    private static final String NAMED_DRAW = OWNER + RENDER + NAMED_VERTICES + "Lorg/joml/Matrix4f;Z" + MODEL + "Z)V";

    @ModifyVariable(method = {RENDER + VERTICES + MODEL + ")V", RENDER + NAMED_VERTICES + MODEL + ")V"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static PoseStack.Pose cheatNpc$alignPlayer(PoseStack.Pose pose) {
        return LimbYsmPose.alignPlayer(pose);
    }

    @Inject(method = "OO0ooo0OooOoO0OoO0ooOO0o", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getProjectionMatrix()Lorg/joml/Matrix4f;"), cancellable = true)
    private static void cheatNpc$limbPose(VertexConsumer vertices, PoseStack.Pose pose, @Coerce Object definition,
                                         float[] transforms, float[] other, int mode, int layer, int light, int overlay,
                                         float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (LimbYsmPieces.building()) return;
        LimbYsmPieces.capture(vertices, pose, definition, transforms, other, mode, layer);
        if (LimbYsmPose.drawFirstPersonArmsOnly()) {
            ci.cancel();
            return;
        }
        LimbYsmPose.apply(definition, transforms);
    }

    @ModifyArg(method = "OO0ooo0OooOoO0OoO0ooOO0o", at = @At(value = "INVOKE", target = DRAW), index = 3, require = 0)
    private static boolean cheatNpc$pieceVertices(boolean compatibility) {
        return compatibility || LimbYsmPieces.needsCompatibilityPass() || LimbYsmPose.active();
    }

    @ModifyArg(method = "OO0ooo0OooOoO0OoO0ooOO0o", at = @At(value = "INVOKE", target = DRAW), index = 2, require = 0)
    private static Matrix4f cheatNpc$pieceProjection(Matrix4f projection) {
        return LimbYsmPieces.sampleProjection(projection);
    }

    @ModifyArg(method = "OO0ooo0OooOoO0OoO0ooOO0o", at = @At(value = "INVOKE", target = NAMED_DRAW), index = 3, require = 0)
    private static boolean cheatNpc$namedPieceVertices(boolean compatibility) {
        return cheatNpc$pieceVertices(compatibility);
    }

    @ModifyArg(method = "OO0ooo0OooOoO0OoO0ooOO0o", at = @At(value = "INVOKE", target = NAMED_DRAW), index = 2, require = 0)
    private static Matrix4f cheatNpc$namedPieceProjection(Matrix4f projection) {
        return cheatNpc$pieceProjection(projection);
    }
}
