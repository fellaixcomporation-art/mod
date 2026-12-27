package ru.rwvisual;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    public static final int[] COLORS = {0xFF8B5CF6, 0xFF38BDF8, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24, 0xFFF87171};
    public static int color = 0;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rwvisual.json");

    public static int accent() {
        return COLORS[color];
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject json = new Gson().fromJson(Files.readString(FILE, StandardCharsets.UTF_8), JsonObject.class);
            if (json.has("color")) color = Math.floorMod(json.get("color").getAsInt(), COLORS.length);
            for (Module m : Module.values()) {
                if (json.has(m.name())) m.enabled = json.get(m.name()).getAsBoolean();
                if (m.options.length > 0 && json.has(m.name() + ".opt")) {
                    m.option = Math.floorMod(json.get(m.name() + ".opt").getAsInt(), m.options.length);
                }
            }
        } catch (Exception e) {
            System.err.println("[RW Visual] Не удалось прочитать настройки: " + e);
        }
    }

    public static void save() {
        JsonObject json = new JsonObject();
        json.addProperty("color", color);
        for (Module m : Module.values()) {
            json.addProperty(m.name(), m.enabled);
            if (m.options.length > 0) json.addProperty(m.name() + ".opt", m.option);
        }
        try {
            Files.writeString(FILE, new Gson().toJson(json), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[RW Visual] Не удалось сохранить настройки: " + e);
        }
    }
}
