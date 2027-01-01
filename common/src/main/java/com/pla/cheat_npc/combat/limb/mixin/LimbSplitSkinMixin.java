package com.pla.cheat_npc.combat.limb.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbSplitRender;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.gore.GoreQuads", remap = false)
abstract class LimbSplitSkinMixin {
    private static final String DRAW = "draw(Lfr/limbbylimb/client/render/DrawTarget;";

    @Inject(method = {
            DRAW + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/RenderType;Ljava/util/List;II)V",
            DRAW + "Lnet/minecraft/class_4587;Lnet/minecraft/class_1921;Ljava/util/List;II)V"
    }, at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$replaceSplitSkin(@Coerce Object target, PoseStack poses, RenderType type, List<?> quads,
                                                 int light, int overlay, CallbackInfo ci) {
        if (LimbSplitRender.skin(poses, target, light)) ci.cancel();
    }
}
