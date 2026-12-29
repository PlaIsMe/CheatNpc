package com.pla.cheat_npc.combat;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.commands.CommandSourceStack;

public interface CombatPower {
    CombatPower NONE = new CombatPower() {};

    default void addCommands(LiteralArgumentBuilder<CommandSourceStack> cheat) {}

    default void tick(PlayerNpcEntity npc) {}

    default boolean controlsMovement(PlayerNpcEntity npc) { return false; }

    default void stop(PlayerNpcEntity npc) {}
}
