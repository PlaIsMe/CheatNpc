package com.pla.cheat_npc;

import com.mojang.logging.LogUtils;
import com.pla.cheat_npc.combat.CombatPower;
import com.pla.cheat_npc.combat.limb.LimbByLimbPower;
import com.pla.cheat_npc.config.CheatConfig;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import org.slf4j.Logger;

public final class CheatNpc {
    public static final String ID = "cheat_npc";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static CombatPower combat = CombatPower.NONE;
    private static CombatPower doomsday = CombatPower.NONE;

    private CheatNpc() {}

    public static void init(CombatPower power) {
        doomsday = power;
        CheatConfig.load();
        LifecycleEvent.SERVER_BEFORE_START.register(server -> CheatConfig.load());
        TickEvent.SERVER_PRE.register(server -> {
            if (server.getTickCount() % 40 == 0) CheatConfig.reloadIfChanged();
        });
        combat = CombatPower.combine(doomsday, LimbByLimbPower.load());
    }

    public static CombatPower combat() {
        return combat;
    }

    public static CombatPower doomsday() {
        return doomsday;
    }
}
