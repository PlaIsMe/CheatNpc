package com.pla.cheat_npc.client;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.config.PatchConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

public final class PatchConfigScreen extends Screen {
    private final Screen parent;
    private boolean enabled;
    private boolean saveFailed;

    public PatchConfigScreen(Screen parent) {
        super(Component.translatable("screen.cheat_npc.patch.title"));
        this.parent = parent;
        PatchConfig.load();
        enabled = PatchConfig.limbByLimb();
    }

    @Override
    protected void init() {
        int top = height / 2 - 54;
        addRenderableWidget(Button.builder(toggleLabel(), button -> {
            enabled = !enabled;
            button.setMessage(toggleLabel());
        }).bounds(width / 2 - 100, top + 22, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> saveChanges())
                .bounds(width / 2 - 104, top + 94, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 4, top + 94, 100, 20).build());
    }

    private Component toggleLabel() {
        return Component.translatable("screen.cheat_npc.patch.toggle", Component.translatable(enabled ? "options.on" : "options.off"));
    }

    private void saveChanges() {
        try {
            PatchConfig.save(enabled);
            onClose();
        } catch (IOException | RuntimeException error) {
            saveFailed = true;
            CheatNpc.LOGGER.warn("Could not save patch.json from the settings screen", error);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int top = height / 2 - 54;
        graphics.drawCenteredString(font, title, width / 2, top, 0xffffff);
        graphics.drawCenteredString(font, Component.translatable("screen.cheat_npc.patch.first_person"), width / 2, top + 49, 0xd0d0d0);
        graphics.drawCenteredString(font, Component.translatable("screen.cheat_npc.patch.third_person"), width / 2, top + 62, 0xd0d0d0);
        String hint = saveFailed ? "save_failed" : "local";
        graphics.drawCenteredString(font, Component.translatable("screen.cheat_npc.patch." + hint), width / 2, top + 77, saveFailed ? 0xff7777 : 0xd0d0d0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
