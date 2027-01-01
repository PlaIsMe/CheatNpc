package com.pla.cheat_npc.entity.goal;

import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public final class CombatPowerGoal extends Goal {
    private final PlayerNpcEntity npc;

    public CombatPowerGoal(PlayerNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.allOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        return CheatNpc.combat().controlsMovement(npc);
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        if (CheatNpc.doomsday().controlsMovement(npc)) npc.setTarget(null);
    }
}
