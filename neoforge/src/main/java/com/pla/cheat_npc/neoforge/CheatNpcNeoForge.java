package com.pla.cheat_npc.neoforge;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.tenrings.DoomsdayPower;
import com.pla.cheat_npc.command.CheatCommands;
import com.pla.cheat_npc.neoforge.client.CheatConfigScreen;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

@Mod(CheatNpc.ID)
public final class CheatNpcNeoForge {
    public CheatNpcNeoForge(ModContainer container) {
        CheatNpc.init(DoomsdayPower.load());
        if (FMLEnvironment.getDist().isClient()) CheatConfigScreen.register(container);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::onLeave);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CheatCommands.register(event.getDispatcher());
    }

    private void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PlayerNpcEntity npc) {
            CheatNpc.combat().stop(npc);
        }
    }
}
