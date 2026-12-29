package com.pla.cheat_npc.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.config.SmartNpcConfigFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public record CheatConfig(double creativeChance, double tenRingsChance) {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final double DEFAULT_CHANCE = 0.1;
    private static CheatConfig current = new CheatConfig(DEFAULT_CHANCE, DEFAULT_CHANCE);

    public static CheatConfig get() {
        return current;
    }

    public static void load() {
        Path file = SmartNpcConfigFiles.directory().resolve("cheat.json");
        try {
            Files.createDirectories(file.getParent());
            if (Files.notExists(file)) {
                JsonObject defaults = new JsonObject();
                defaults.addProperty("creative_chance", DEFAULT_CHANCE);
                defaults.addProperty("ten_rings_chance", DEFAULT_CHANCE);
                Files.writeString(file, GSON.toJson(defaults) + System.lineSeparator());
            }
            JsonObject config = GSON.fromJson(Files.readString(file), JsonObject.class);
            current = new CheatConfig(probability(config, "creative_chance"), probability(config, "ten_rings_chance"));
            if (config != null && config.remove("ten_rings_auto_break_blocks") != null) {
                Files.writeString(file, GSON.toJson(config) + System.lineSeparator());
            }
        } catch (IOException | RuntimeException error) {
            CheatNpc.LOGGER.warn("Could not read {}. Using default probabilities.", file, error);
        }
    }

    private static double probability(JsonObject config, String name) {
        if (config != null && config.has(name) && config.get(name).isJsonPrimitive()
                && config.getAsJsonPrimitive(name).isNumber()) {
            double chance = config.get(name).getAsDouble();
            if (Double.isFinite(chance) && chance >= 0.0 && chance <= 1.0) {
                return chance;
            }
        }
        if (config != null && config.has(name)) {
            CheatNpc.LOGGER.warn("{} must be a number between 0 and 1. Using {}.", name, DEFAULT_CHANCE);
        }
        return DEFAULT_CHANCE;
    }
}
