package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.NpcDisplay;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.tenrings.DoomsdayClientView;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderDispatcher.class)
abstract class LimbActorRenderMixin {
    // Extract the native AvatarRenderState before either mod applies its player pose.
    @ModifyVariable(method = "extractEntity", at = @At("HEAD"), argsOnly = true)
    private Entity cheatNpc$actor(Entity entity) {
        if (entity instanceof PlayerNpcEntity npc && (DoomsdayClientView.performing(npc) || LimbClientActor.hasScene(npc))) {
            return NpcDisplay.of(npc);
        }
        return entity;
    }
}
