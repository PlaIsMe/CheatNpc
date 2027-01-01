package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbSplitRender;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.gore.SplitRemains", remap = false)
abstract class LimbSplitRemainsMixin {
    private static final String DRAW = "Lfr/limbbylimb/client/gore/SplitRenderer;draw(Lfr/limbbylimb/client/gore/SplitMesh;";
    private static final String TARGET = "Lfr/limbbylimb/client/render/DrawTarget;)V";

    @ModifyVariable(method = {"hides", "keepLayer"}, at = @At("HEAD"), argsOnly = true)
    private static Entity cheatNpc$trackedBody(Entity actor) {
        return actor instanceof LivingEntity living ? LimbClientActor.original(living) : actor;
    }

    @ModifyVariable(method = "letGo", at = @At("HEAD"), argsOnly = true)
    private static LivingEntity cheatNpc$keepTrackedBody(LivingEntity actor) {
        return LimbClientActor.original(actor);
    }

    @Inject(method = "pose", at = @At("RETURN"))
    private static void cheatNpc$posedBody(@Coerce Object body, float partialTick, CallbackInfo ci) {
        LimbSplitRender.body(body);
    }

    @Inject(method = "draw", at = @At("RETURN"))
    private static void cheatNpc$releaseSplitFrame(@Coerce Object target, PoseStack poses, Vec3 camera, float partialTick, CallbackInfo ci) {
        LimbSplitRender.body(null);
    }

    @WrapOperation(method = "draw", at = {
            @At(value = "INVOKE", target = DRAW + "Lnet/minecraft/resources/ResourceLocation;IILcom/mojang/blaze3d/vertex/PoseStack;" + TARGET),
            @At(value = "INVOKE", target = DRAW + "Lnet/minecraft/class_2960;IILnet/minecraft/class_4587;" + TARGET)
    }, require = 0)
    private static void cheatNpc$halfSkin(@Coerce Object mesh, ResourceLocation texture, int light, int overlay, PoseStack poses,
                                         @Coerce Object target, Operation<Void> original) {
        try (var scope = LimbSplitRender.half(mesh)) {
            original.call(mesh, texture, light, overlay, poses, target);
        }
    }
}
