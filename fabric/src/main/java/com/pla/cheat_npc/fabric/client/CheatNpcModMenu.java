package com.pla.cheat_npc.fabric.client;

import com.pla.cheat_npc.client.PatchConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class CheatNpcModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return PatchConfigScreen::new;
    }
}
