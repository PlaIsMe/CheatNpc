package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class LimbClientRiderMixin {
    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
            at = @At("HEAD"), cancellable = true)
    private void cheatNpc$holdInFront(Entity rider, Entity.MoveFunction move, CallbackInfo ci) {
        if (!((Object) this instanceof PlayerNpcEntity npc) || !npc.level().isClientSide()) return;
        var feet = LimbClientActor.heldFeet(npc, rider);
        if (feet == null) return;
        move.accept(rider, feet.x, feet.y, feet.z);
        ci.cancel();
    }
}
