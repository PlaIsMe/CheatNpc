package com.pla.cheat_npc.forge;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.tenrings.DoomsdayPower;
import com.pla.cheat_npc.command.CheatCommands;
import com.pla.cheat_npc.forge.client.CheatConfigScreen;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

@Mod(CheatNpc.ID)
public final class CheatNpcForge {
    public CheatNpcForge() {
        CheatNpc.init(DoomsdayPower.load());
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> CheatConfigScreen::register);
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onLeave);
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
