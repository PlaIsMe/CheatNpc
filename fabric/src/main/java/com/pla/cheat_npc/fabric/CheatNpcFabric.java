package com.pla.cheat_npc.fabric;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.tenrings.DoomsdayPower;
import com.pla.cheat_npc.command.CheatCommands;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class CheatNpcFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CheatNpc.init(DoomsdayPower.load());
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof PlayerNpcEntity npc) CheatNpc.combat().stop(npc);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> CheatCommands.register(dispatcher));
    }
}
