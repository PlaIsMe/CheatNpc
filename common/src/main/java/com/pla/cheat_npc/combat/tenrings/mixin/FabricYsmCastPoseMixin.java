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
@Mixin(targets = "com.elfmcys.yesstevemodel.oo0o0o0O0o0o00OOOOOooOOo", remap = false)
abstract class FabricYsmCastPoseMixin {
    @ModifyVariable(method = "OoOo0OooO0OOO0Oo00000o00(Lnet/minecraft/class_4588;Lnet/minecraft/class_4587$class_4665;Lcom/elfmcys/yesstevemodel/oO0OoOoO0000oOOO0OO0O0oo;[F[FIIIIFFFF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static PoseStack.Pose cheatNpc$alignPlayer(PoseStack.Pose pose) {
        return LimbYsmPose.alignPlayer(pose);
    }

    @Inject(method = "OoOo0OooO0OOO0Oo00000o00", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getProjectionMatrix()Lorg/joml/Matrix4f;"), cancellable = true)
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

    @ModifyArg(method = "OoOo0OooO0OOO0Oo00000o00", at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/oo0o0o0O0o0o00OOOOOooOOo;OoOo0OooO0OOO0Oo00000o00(Lnet/minecraft/class_4588;Lnet/minecraft/class_4587$class_4665;Lorg/joml/Matrix4f;ZLcom/elfmcys/yesstevemodel/oO0OoOoO0000oOOO0OO0O0oo;[F[FIIIIFFFFZ)V"), index = 3, require = 0)
    private static boolean cheatNpc$pieceVertices(boolean compatibility) {
        return compatibility || LimbYsmPieces.needsCompatibilityPass() || LimbYsmPose.active();
    }

    @ModifyArg(method = "OoOo0OooO0OOO0Oo00000o00", at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/oo0o0o0O0o0o00OOOOOooOOo;OoOo0OooO0OOO0Oo00000o00(Lnet/minecraft/class_4588;Lnet/minecraft/class_4587$class_4665;Lorg/joml/Matrix4f;ZLcom/elfmcys/yesstevemodel/oO0OoOoO0000oOOO0OO0O0oo;[F[FIIIIFFFFZ)V"), index = 2, require = 0)
    private static Matrix4f cheatNpc$pieceProjection(Matrix4f projection) {
        return LimbYsmPieces.sampleProjection(projection);
    }
}
