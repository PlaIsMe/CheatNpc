package com.pla.cheat_npc.combat.limb.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerLevel.class)
public interface LimbServerLevelAccess {
    @Invoker("tickPassenger")
    void cheatNpc$tickPassenger(Entity vehicle, Entity passenger);
}
