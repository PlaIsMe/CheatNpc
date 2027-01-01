package com.pla.cheat_npc.combat.limb.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pla.cheat_npc.combat.limb.LimbYsmPieces;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiBufferSource.BufferSource.class)
abstract class LimbYsmBufferMixin {
    @Inject(method = "getBuffer", at = @At("RETURN"))
    private void cheatNpc$rememberLayer(RenderType type, CallbackInfoReturnable<VertexConsumer> result) {
        LimbYsmPieces.buffer(type, result.getReturnValue());
    }
}
