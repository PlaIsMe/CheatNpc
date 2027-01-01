package com.pla.cheat_npc.forge.client;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.client.PatchConfigScreen;
import com.pla.cheat_npc.config.CheatConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

import java.io.IOException;

public final class CheatConfigScreen extends Screen {
    private final Screen parent;
    private String creative;
    private String tenRings;
    private String limb;
    private Button save;
    private boolean saveFailed;

    private CheatConfigScreen(Screen parent) {
        super(Component.translatable("screen.cheat_npc.config.title"));
        this.parent = parent;
        CheatConfig.load();
        CheatConfig config = CheatConfig.get();
        creative = Double.toString(config.creativeChance());
        tenRings = Double.toString(config.tenRingsChance());
        limb = Double.toString(config.limbByLimbChance());
    }

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new CheatConfigScreen(parent)));
    }

    @Override
    protected void init() {
        int top = height / 2 - 69;
        save = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> saveChanges())
                .bounds(width / 2 - 104, top + 91, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 4, top + 91, 100, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.cheat_npc.patch.title"), button -> minecraft.setScreen(new PatchConfigScreen(this)))
                .bounds(width / 2 - 104, top + 115, 208, 20).build());

        addChanceField("creative", top, creative, value -> creative = value);
        addChanceField("ten_rings", top + 23, tenRings, value -> tenRings = value);
        addChanceField("limb", top + 46, limb, value -> limb = value);
        updateSaveButton();
    }

    private void addChanceField(String key, int y, String value, java.util.function.Consumer<String> update) {
        EditBox box = new EditBox(font, width / 2 + 38, y, 66, 18, label(key));
        box.setMaxLength(32);
        box.setValue(value);
        box.setResponder(text -> {
            update.accept(text);
            saveFailed = false;
            updateSaveButton();
        });
        addRenderableWidget(box);
    }

    private void updateSaveButton() {
        save.active = CheatConfig.validChance(parse(creative)) && CheatConfig.validChance(parse(tenRings))
                && CheatConfig.validChance(parse(limb));
    }

    private void saveChanges() {
        try {
            CheatConfig.save(new CheatConfig(parse(creative), parse(tenRings), parse(limb)));
            onClose();
        } catch (IOException | RuntimeException error) {
            saveFailed = true;
            CheatNpc.LOGGER.warn("Could not save Cheat NPC configuration from the Forge screen", error);
        }
    }

    private static double parse(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException error) {
            return Double.NaN;
        }
    }

    private static Component label(String key) {
        return Component.translatable("screen.cheat_npc.config." + key);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int top = height / 2 - 69;
        graphics.drawCenteredString(font, title, width / 2, top - 26, 0xffffff);
        graphics.drawString(font, label("creative"), width / 2 - 104, top + 5, 0xffffff);
        graphics.drawString(font, label("ten_rings"), width / 2 - 104, top + 28, 0xffffff);
        graphics.drawString(font, label("limb"), width / 2 - 104, top + 51, 0xffffff);
        String help = saveFailed ? "save_failed" : minecraft.getConnection() != null && !minecraft.hasSingleplayerServer()
                ? "remote" : "hint";
        graphics.drawCenteredString(font, label(help), width / 2, top + 73, saveFailed || !save.active ? 0xff7777 : 0xb0b0b0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
