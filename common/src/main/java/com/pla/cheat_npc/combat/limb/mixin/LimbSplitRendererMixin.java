package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbSplitRender;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.gore.SplitRenderer", remap = false)
abstract class LimbSplitRendererMixin {
    private static final String START = "draw(Lfr/limbbylimb/client/gore/SplitRenderer$Body;Lfr/limbbylimb/client/grab/SplitPose;";
    private static final String END = "Lfr/limbbylimb/client/render/DrawTarget;)V";

    @WrapMethod(method = {
            START + "Lnet/minecraft/world/entity/Entity;Lcom/mojang/blaze3d/vertex/PoseStack;" + END,
            START + "Lnet/minecraft/class_1297;Lnet/minecraft/class_4587;" + END
    }, require = 0)
    private static void cheatNpc$heldSkin(@Coerce Object body, @Coerce Object split, Entity actor, PoseStack poses,
                                         @Coerce Object target, Operation<Void> original) {
        Entity owner = actor instanceof LivingEntity living ? LimbClientActor.original(living) : actor;
        try (var scope = new LimbSplitRender(owner, split, 0, body)) {
            original.call(body, split, actor, poses, target);
        }
    }
}
