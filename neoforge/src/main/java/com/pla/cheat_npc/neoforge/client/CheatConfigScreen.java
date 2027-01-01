package com.pla.cheat_npc.neoforge.client;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.client.PatchConfigScreen;
import com.pla.cheat_npc.config.CheatConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.fml.ModContainer;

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

    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new CheatConfigScreen(parent));
    }

    @Override
    protected void init() {
        int top = height / 2 - 69;
        save = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> saveChanges())
                .bounds(width / 2 - 104, top + 91, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 4, top + 91, 100, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.cheat_npc.patch.title"), button -> minecraft.gui.setScreen(new PatchConfigScreen(this)))
                .bounds(width / 2 - 104, top + 115, 208, 20).build());

        addChanceField("creative", top, creative, value -> creative = value);
        addChanceField("limb", top + 23, limb, value -> limb = value);
        addChanceField("ten_rings", top + 46, tenRings, value -> tenRings = value);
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
        save.active = CheatConfig.validChance(parse(creative))
                && CheatConfig.validChance(parse(tenRings))
                && CheatConfig.validChance(parse(limb));
    }

    private void saveChanges() {
        try {
            CheatConfig.save(new CheatConfig(parse(creative), parse(tenRings), parse(limb)));
            onClose();
        } catch (IOException | RuntimeException error) {
            saveFailed = true;
            CheatNpc.LOGGER.warn("Could not save Cheat NPC configuration from the NeoForge screen", error);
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
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int top = height / 2 - 69;
        graphics.centeredText(font, title, width / 2, top - 26, 0xffffffff);
        graphics.text(font, label("creative"), width / 2 - 104, top + 5, 0xffffffff);
        graphics.text(font, label("limb"), width / 2 - 104, top + 28, 0xffffffff);
        graphics.text(font, label("ten_rings"), width / 2 - 104, top + 51, 0xffffffff);
        String help = saveFailed ? "save_failed" : minecraft.getConnection() != null && !minecraft.hasSingleplayerServer()
                ? "remote" : "hint";
        graphics.centeredText(font, label(help), width / 2, top + 73, saveFailed || !save.active ? 0xffff7777 : 0xffb0b0b0);
    }
}
