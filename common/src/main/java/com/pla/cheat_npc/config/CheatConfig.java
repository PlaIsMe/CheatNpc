package com.pla.cheat_npc.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.config.SmartNpcConfigFiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;

public record CheatConfig(double creativeChance, double tenRingsChance, double limbByLimbChance) {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final double DEFAULT_CHANCE = 0.1;
    private static final String CREATIVE_CHANCE = "creative_chance";
    private static final String RINGS_CHANCE = "ten_rings_chance";
    private static final String LIMB_CHANCE = "limb_by_limb_chance";
    private static final CheatConfig DEFAULTS = new CheatConfig(DEFAULT_CHANCE, DEFAULT_CHANCE, DEFAULT_CHANCE);
    private static volatile CheatConfig current = DEFAULTS;
    private static FileStamp seen;

    public static CheatConfig get() {
        return current;
    }

    public static synchronized void load() {
        refresh(true);
    }

    public static synchronized void reloadIfChanged() {
        refresh(false);
    }

    private static void refresh(boolean force) {
        Path file = path();
        try {
            FileStamp stamp = FileStamp.read(file);
            if (!force && stamp.equals(seen)) return;
            seen = stamp;
            JsonObject json = read(file);
            current = new CheatConfig(probability(json, CREATIVE_CHANCE), probability(json, RINGS_CHANCE), probability(json, LIMB_CHANCE));
            if (json.remove("ten_rings_auto_break_blocks") != null || !json.has(LIMB_CHANCE)) {
                if (!json.has(LIMB_CHANCE)) json.addProperty(LIMB_CHANCE, DEFAULT_CHANCE);
                write(file, json);
            }
            CheatNpc.LOGGER.debug("Loaded Cheat NPC chances {}", current);
        } catch (NoSuchFileException missing) {
            try {
                if (Files.notExists(file)) save(DEFAULTS);
            } catch (IOException error) {
                report(file, error);
            }
        } catch (IOException | RuntimeException error) {
            report(file, error);
        }
    }

    public static synchronized void save(CheatConfig config) throws IOException {
        if (!validChance(config.creativeChance) || !validChance(config.tenRingsChance) || !validChance(config.limbByLimbChance)) {
            throw new IllegalArgumentException("Chances must be between 0 and 1");
        }
        Path file = path();
        JsonObject json;
        try {
            json = read(file);
        } catch (NoSuchFileException missing) {
            json = new JsonObject();
        }
        json.addProperty(CREATIVE_CHANCE, config.creativeChance);
        json.addProperty(RINGS_CHANCE, config.tenRingsChance);
        json.addProperty(LIMB_CHANCE, config.limbByLimbChance);
        json.remove("ten_rings_auto_break_blocks");
        write(file, json);
        current = config;
    }

    private static Path path() {
        return SmartNpcConfigFiles.directory().resolve("cheat.json");
    }

    private static JsonObject read(Path file) throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        // Accept a trailing comma after the last setting in this flat JSON object.
        JsonObject config = GSON.fromJson(text.replaceFirst(",(\\s*}\\s*)\\z", "$1"), JsonObject.class);
        if (config == null) throw new IOException("Expected a JSON object");
        return config;
    }

    private static void write(Path file, JsonObject json) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "cheat-", ".json.tmp");
        try {
            Files.writeString(temporary, GSON.toJson(json) + System.lineSeparator(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        seen = FileStamp.read(file);
    }

    private static void report(Path file, Exception error) {
        CheatNpc.LOGGER.warn("Could not read or save {}. Keeping the current Cheat NPC probabilities.", file, error);
    }

    private static double probability(JsonObject config, String name) {
        if (config.has(name) && config.get(name).isJsonPrimitive() && config.getAsJsonPrimitive(name).isNumber()) {
            double chance = config.get(name).getAsDouble();
            if (validChance(chance)) return chance;
        }
        if (config.has(name)) CheatNpc.LOGGER.warn("{} must be a number between 0 and 1. Using {}.", name, DEFAULT_CHANCE);
        return DEFAULT_CHANCE;
    }

    public static boolean validChance(double chance) {
        return Double.isFinite(chance) && chance >= 0.0 && chance <= 1.0;
    }

    private record FileStamp(FileTime modifiedAt, long size, Object key) {
        private static FileStamp read(Path file) throws IOException {
            BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
            return new FileStamp(attrs.lastModifiedTime(), attrs.size(), attrs.fileKey());
        }
    }
}
