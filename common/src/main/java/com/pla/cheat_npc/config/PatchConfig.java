package com.pla.cheat_npc.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.config.SmartNpcConfigFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Local visual patches. Each viewer selects their own settings. */
public final class PatchConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String LIMB_PATCH = "limb_by_limb_patch";
    private static boolean limbByLimb = true;

    private PatchConfig() {}

    public static boolean limbByLimb() {
        return limbByLimb;
    }

    public static void load() {
        try {
            var value = read().get(LIMB_PATCH);
            if (value == null) save(true);
            else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) limbByLimb = value.getAsBoolean();
            else CheatNpc.LOGGER.warn("{} must be true or false in {}", LIMB_PATCH, path());
        } catch (IOException | RuntimeException error) {
            CheatNpc.LOGGER.warn("Could not load {}", path(), error);
        }
    }

    public static void save(boolean enabled) throws IOException {
        Path file = path();
        JsonObject json = read();
        json.addProperty(LIMB_PATCH, enabled);
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "patch-", ".json.tmp");
        try {
            Files.writeString(temporary, GSON.toJson(json) + System.lineSeparator());
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        limbByLimb = enabled;
    }

    private static JsonObject read() throws IOException {
        try {
            return JsonParser.parseString(Files.readString(path())).getAsJsonObject();
        } catch (NoSuchFileException missing) {
            return new JsonObject();
        }
    }

    private static Path path() {
        return SmartNpcConfigFiles.directory().resolve("patch.json");
    }
}
