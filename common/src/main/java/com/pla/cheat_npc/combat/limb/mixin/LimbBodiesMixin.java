package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "fr.limbbylimb.limb.LimbBodies", remap = false)
abstract class LimbBodiesMixin {
    @Unique private static Object cheatNpc$flesh;

    @Inject(method = "kind", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$npcBody(Entity entity, CallbackInfoReturnable<Object> cir) {
        if (!(entity instanceof PlayerNpcEntity)) return;
        if (cheatNpc$flesh == null) {
            try {
                cheatNpc$flesh = Class.forName("fr.limbbylimb.limb.BodyKind").getField("FLESH").get(null);
            } catch (ReflectiveOperationException error) {
                return;
            }
        }
        cir.setReturnValue(cheatNpc$flesh);
    }

    @Inject(method = "frameScale", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$npcScale(LivingEntity entity, CallbackInfoReturnable<Float> cir) {
        if (entity instanceof PlayerNpcEntity) cir.setReturnValue(entity.getScale());
    }
}
