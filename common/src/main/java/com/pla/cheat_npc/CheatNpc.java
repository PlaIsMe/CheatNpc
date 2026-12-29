package com.pla.cheat_npc;

import com.mojang.logging.LogUtils;
import com.pla.cheat_npc.combat.CombatPower;
import com.pla.cheat_npc.config.CheatConfig;
import org.slf4j.Logger;

public final class CheatNpc {
    public static final String ID = "cheat_npc";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static CombatPower combat = CombatPower.NONE;

    private CheatNpc() {}

    public static void init(CombatPower power) {
        combat = power;
        CheatConfig.load();
    }

    public static CombatPower combat() {
        return combat;
    }
}
