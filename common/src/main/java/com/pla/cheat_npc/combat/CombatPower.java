package com.pla.cheat_npc.combat;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.level.storage.ValueOutput;

public interface CombatPower {
    CombatPower NONE = new CombatPower() {};

    static CombatPower combine(CombatPower first, CombatPower second) {
        if (first == NONE) return second;
        if (second == NONE) return first;
        return new CombatPower() {
            @Override
            public void addCommands(LiteralArgumentBuilder<CommandSourceStack> cheat) {
                first.addCommands(cheat);
                second.addCommands(cheat);
            }

            @Override
            public void tick(PlayerNpcEntity npc) {
                first.tick(npc);
                second.tick(npc);
            }

            @Override
            public boolean controlsMovement(PlayerNpcEntity npc) {
                return first.controlsMovement(npc) || second.controlsMovement(npc);
            }

            @Override
            public boolean locksTravel(PlayerNpcEntity npc) {
                return first.locksTravel(npc) || second.locksTravel(npc);
            }

            @Override
            public void saveHand(PlayerNpcEntity npc, ValueOutput tag) {
                first.saveHand(npc, tag);
                second.saveHand(npc, tag);
            }

            @Override
            public void stop(PlayerNpcEntity npc) {
                first.stop(npc);
                second.stop(npc);
            }
        };
    }

    default void addCommands(LiteralArgumentBuilder<CommandSourceStack> cheat) {}

    default void tick(PlayerNpcEntity npc) {}

    default boolean controlsMovement(PlayerNpcEntity npc) { return false; }

    default boolean locksTravel(PlayerNpcEntity npc) { return controlsMovement(npc); }

    default void saveHand(PlayerNpcEntity npc, ValueOutput tag) {}

    default void stop(PlayerNpcEntity npc) {}
}
