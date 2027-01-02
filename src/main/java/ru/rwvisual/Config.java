package ru.rwvisual;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    public static final int[] COLORS = {0xFF8B5CF6, 0xFF38BDF8, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24, 0xFFF87171};
    /** -1 - свой цвет темы из палитры. */
    public static int color = 0;
    public static int themeRgb = 0x8B5CF6;
    public static boolean english;
    /** Своё небо и туман. */
    public static int skyRgb = 0x6A3D8F;
    public static int fogRgb = 0xF2915A;
    public static float fogNear = 0.3f;
    public static float fogFar = 1f;
    public static boolean skyPaint = true;
    public static boolean fogPaint = true;
    /** Номер фона меню. */
    public static int background;
    /** Свои команды на клавишах: код клавиши -> команда. */
    public static final java.util.Map<Integer, String> COMMANDS = new java.util.LinkedHashMap<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rwvisual.json");

    /** Палитра для отдельных функций. Номер после последнего цвета означает радугу. */
    public static final int[] PALETTE = {0xFF8B5CF6, 0xFF38BDF8, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24,
            0xFFF87171, 0xFFFFFFFF, 0xFFF97316};
    /** Настройки графики до буста FPS, чтобы вернуть их обратно. */
    public static JsonObject backup;

    public static int of(Module m) {
        if (m.color == -2) return 0xFF000000 | m.rgb;
        if (m.color < 0) return accent();
        if (m.color < PALETTE.length) return PALETTE[m.color];
        float hue = (System.currentTimeMillis() % 4000) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.7f, 1f);
    }

    public static int alpha(int color, float alpha) {
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int accent() {
        return color < 0 ? 0xFF000000 | themeRgb : COLORS[color];
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject json = new Gson().fromJson(Files.readString(FILE, StandardCharsets.UTF_8), JsonObject.class);
            if (json.has("color")) color = Math.max(-1, Math.min(COLORS.length - 1, json.get("color").getAsInt()));
            if (json.has("themeRgb")) themeRgb = json.get("themeRgb").getAsInt();
            if (json.has("background")) background = json.get("background").getAsInt();
            if (json.has("cosmetics")) {
                Cosmetics.EQUIPPED.clear();
                for (com.google.gson.JsonElement element : json.getAsJsonArray("cosmetics")) {
                    Cosmetics.EQUIPPED.add(element.getAsString());
                }
            }
            if (json.has("skyRgb")) skyRgb = json.get("skyRgb").getAsInt();
            if (json.has("fogRgb")) fogRgb = json.get("fogRgb").getAsInt();
            if (json.has("fogNear")) fogNear = json.get("fogNear").getAsFloat();
            if (json.has("fogFar")) fogFar = json.get("fogFar").getAsFloat();
            if (json.has("skyPaint")) skyPaint = json.get("skyPaint").getAsBoolean();
            if (json.has("fogPaint")) fogPaint = json.get("fogPaint").getAsBoolean();
            if (json.has("english")) english = json.get("english").getAsBoolean();
            if (json.has("schematic")) Schematics.placed = json.get("schematic").getAsString();
            if (json.has("schematicAt")) {
                Schematics.origin = net.minecraft.util.math.BlockPos.fromLong(json.get("schematicAt").getAsLong());
            }
            if (json.has("schematicTurn")) Schematics.rotation = Math.floorMod(json.get("schematicTurn").getAsInt(), 4);
            if (json.has("skin")) Skins.selected = json.get("skin").getAsString();
            if (json.has("skinSlim")) Skins.slim = json.get("skinSlim").getAsBoolean();
            if (json.has("account")) Accounts.current = json.get("account").getAsString();
            if (json.has("accounts")) {
                Accounts.ALL.clear();
                for (com.google.gson.JsonElement element : json.getAsJsonArray("accounts")) {
                    Accounts.ALL.add(element.getAsString());
                }
            }
            if (json.has("commands")) {
                COMMANDS.clear();
                for (var entry : json.getAsJsonObject("commands").entrySet()) {
                    COMMANDS.put(Integer.parseInt(entry.getKey()), entry.getValue().getAsString());
                }
            }
            if (json.has("waypoints")) {
                Waypoint.ALL.clear();
                for (com.google.gson.JsonElement element : json.getAsJsonArray("waypoints")) {
                    Waypoint.ALL.add(new Gson().fromJson(element, Waypoint.class));
                }
            }
            if (json.has("crosshair")) Crosshairs.decode(json.get("crosshair").getAsString());
            if (json.has("hands")) {
                float[] saved = new Gson().fromJson(json.get("hands"), float[].class);
                for (int i = 0; i < saved.length && i < 10; i++) Hands.VALUES[i / 5][i % 5] = saved[i];
            }
            if (json.has("handPower")) Hands.power = json.get("handPower").getAsFloat();
            if (json.has("handSpeed")) Hands.speed = json.get("handSpeed").getAsFloat();
            if (json.has("handIdle")) Hands.idle = Math.floorMod(json.get("handIdle").getAsInt(), 3);
            if (json.has("handNoDrop")) Hands.noDrop = json.get("handNoDrop").getAsBoolean();
            if (json.has("glow")) {
                Glow.Set[] saved = new Gson().fromJson(json.get("glow"), Glow.Set[].class);
                for (int i = 0; i < saved.length && i < Glow.SETS.length; i++) {
                    saved[i].style = Math.floorMod(saved[i].style, Glow.STYLES.length);
                    Glow.SETS[i] = saved[i];
                }
            }
            if (json.has("hitRgb")) Glow.hitRgb = json.get("hitRgb").getAsInt();
            if (json.has("critRgb")) Glow.critRgb = json.get("critRgb").getAsInt();
            if (json.has("hitPower")) Glow.hitPower = json.get("hitPower").getAsFloat();
            if (json.has("hitTime")) Glow.hitTime = json.get("hitTime").getAsFloat();
            if (json.has("charm")) Charms.selected = json.get("charm").getAsString();
            if (json.has("charmSize")) Charms.size = json.get("charmSize").getAsFloat();
            if (json.has("aimBest")) MainMenuScreen.Games.aimBest = json.get("aimBest").getAsInt();
            if (json.has("snakeBest")) MainMenuScreen.Games.snakeBest = json.get("snakeBest").getAsInt();
            if (json.has("mergeBest")) MainMenuScreen.Games.mergeBest = json.get("mergeBest").getAsInt();
            if (json.has("helpers")) {
                for (var entry : json.getAsJsonObject("helpers").entrySet()) {
                    Helpers.OWN.put(entry.getKey(), entry.getValue().getAsInt());
                }
            }
            if (json.has("backup")) backup = json.getAsJsonObject("backup");
            for (Module m : Module.values()) {
                if (json.has(m.name() + ".color")) m.color = json.get(m.name() + ".color").getAsInt();
                if (json.has(m.name() + ".color2")) m.color2 = json.get(m.name() + ".color2").getAsInt();
                if (json.has(m.name() + ".lift")) m.lift = json.get(m.name() + ".lift").getAsFloat();
                if (json.has(m.name() + ".size")) m.size = json.get(m.name() + ".size").getAsFloat();
                if (json.has(m.name() + ".speed")) m.speed = json.get(m.name() + ".speed").getAsFloat();
                if (json.has(m.name() + ".alpha")) m.alpha = json.get(m.name() + ".alpha").getAsFloat();
                if (json.has(m.name() + ".amount")) m.amount = json.get(m.name() + ".amount").getAsFloat();
                if (json.has(m.name() + ".key")) m.key = json.get(m.name() + ".key").getAsInt();
                if (json.has(m.name() + ".x")) m.x = json.get(m.name() + ".x").getAsFloat();
                if (json.has(m.name() + ".y")) m.y = json.get(m.name() + ".y").getAsFloat();
                if (json.has(m.name() + ".file")) m.file = json.get(m.name() + ".file").getAsString();
                if (json.has(m.name() + ".power")) m.power = json.get(m.name() + ".power").getAsInt();
                if (json.has(m.name() + ".slots")) m.slots = json.get(m.name() + ".slots").getAsInt();
                if (json.has(m.name() + ".rgb")) m.rgb = json.get(m.name() + ".rgb").getAsInt();
                if (json.has(m.name())) m.enabled = json.get(m.name()).getAsBoolean();
                if (m.options.length > 0 && json.has(m.name() + ".opt")) {
                    m.option = Math.floorMod(json.get(m.name() + ".opt").getAsInt(), m.options.length);
                }
            }
            // клон не включается сам после запуска игры
            Module.CLONE.enabled = false;
        } catch (Exception e) {
            System.err.println("[MinusVisual] Не удалось прочитать настройки: " + e);
        }
    }

    public static void save() {
        JsonObject json = new JsonObject();
        json.addProperty("color", color);
        json.addProperty("themeRgb", themeRgb);
        json.addProperty("english", english);
        json.addProperty("skyRgb", skyRgb);
        json.addProperty("fogRgb", fogRgb);
        json.addProperty("fogNear", fogNear);
        json.addProperty("fogFar", fogFar);
        json.addProperty("skyPaint", skyPaint);
        json.addProperty("fogPaint", fogPaint);
        json.add("cosmetics", new Gson().toJsonTree(Cosmetics.EQUIPPED));
        float[] hands = new float[10];
        for (int i = 0; i < 10; i++) hands[i] = Hands.VALUES[i / 5][i % 5];
        json.add("hands", new Gson().toJsonTree(hands));
        json.addProperty("handPower", Hands.power);
        json.addProperty("handSpeed", Hands.speed);
        json.addProperty("handIdle", Hands.idle);
        json.addProperty("handNoDrop", Hands.noDrop);
        json.add("glow", new Gson().toJsonTree(Glow.SETS));
        json.addProperty("hitRgb", Glow.hitRgb);
        json.addProperty("critRgb", Glow.critRgb);
        json.addProperty("hitPower", Glow.hitPower);
        json.addProperty("hitTime", Glow.hitTime);
        json.addProperty("charm", Charms.selected);
        json.addProperty("charmSize", Charms.size);
        json.addProperty("aimBest", MainMenuScreen.Games.aimBest);
        json.addProperty("snakeBest", MainMenuScreen.Games.snakeBest);
        json.addProperty("mergeBest", MainMenuScreen.Games.mergeBest);
        json.add("helpers", new Gson().toJsonTree(Helpers.OWN));
        json.addProperty("background", background);
        json.addProperty("skin", Skins.selected);
        json.addProperty("skinSlim", Skins.slim);
        json.addProperty("account", Accounts.current);
        json.add("accounts", new Gson().toJsonTree(Accounts.ALL));
        json.addProperty("schematic", Schematics.placed);
        json.addProperty("schematicAt", Schematics.origin.asLong());
        json.addProperty("schematicTurn", Schematics.rotation);
        for (Module m : Module.values()) {
            json.addProperty(m.name(), m.enabled);
            json.addProperty(m.name() + ".rgb", m.rgb);
            json.addProperty(m.name() + ".slots", m.slots);
            json.addProperty(m.name() + ".power", m.power);
            json.addProperty(m.name() + ".file", m.file);
            json.addProperty(m.name() + ".alpha", m.alpha);
            json.addProperty(m.name() + ".amount", m.amount);
            json.addProperty(m.name() + ".key", m.key);
            json.addProperty(m.name() + ".x", m.x);
            json.addProperty(m.name() + ".y", m.y);
            json.addProperty(m.name() + ".color", m.color);
            json.addProperty(m.name() + ".color2", m.color2);
            json.addProperty(m.name() + ".lift", m.lift);
            json.addProperty(m.name() + ".size", m.size);
            json.addProperty(m.name() + ".speed", m.speed);
            if (m.options.length > 0) json.addProperty(m.name() + ".opt", m.option);
        }
        if (backup != null) json.add("backup", backup);
        JsonObject commands = new JsonObject();
        COMMANDS.forEach((key, command) -> commands.addProperty(String.valueOf(key), command));
        json.add("commands", commands);
        json.addProperty("crosshair", Crosshairs.encode());
        json.add("waypoints", new Gson().toJsonTree(Waypoint.ALL));
        try {
            Files.writeString(FILE, new Gson().toJson(json), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[MinusVisual] Не удалось сохранить настройки: " + e);
        }
    }
}
