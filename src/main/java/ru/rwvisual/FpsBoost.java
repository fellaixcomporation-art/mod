package ru.rwvisual;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

/** Временно снижает тяжёлые настройки графики и возвращает их при выключении. */
public final class FpsBoost {
    public static void update(MinecraftClient client) {
        JsonObject old = Config.backup;
        boolean on = Module.FPS_BOOST.enabled;
        if (old != null && (!on || old.get("level").getAsInt() != Module.FPS_BOOST.option)) {
            restore(client.options, old);
            Config.backup = null;
            client.options.write();
            Config.save();
        }
        if (on && Config.backup == null) {
            apply(client.options);
            client.options.write();
            Config.save();
        }
    }

    /** Значение перечисления по имени: типы настроек называть не нужно. */
    private static <E extends Enum<E>> void set(SimpleOption<E> option, String name) {
        option.setValue(Enum.valueOf(option.getValue().getDeclaringClass(), name));
    }

    private static void apply(GameOptions options) {
        JsonObject old = new JsonObject();
        old.addProperty("level", Module.FPS_BOOST.option);
        old.addProperty("view", options.getViewDistance().getValue());
        old.addProperty("simulation", options.getSimulationDistance().getValue());
        old.addProperty("shadows", options.getEntityShadows().getValue());
        old.addProperty("blend", options.getBiomeBlendRadius().getValue());
        old.addProperty("ao", options.getAo().getValue());
        old.addProperty("vsync", options.getEnableVsync().getValue());
        old.addProperty("maxfps", options.getMaxFps().getValue());
        old.addProperty("blur", options.getMenuBackgroundBlurriness().getValue());
        old.addProperty("distance", options.getEntityDistanceScaling().getValue());
        old.addProperty("clouds", options.getCloudRenderMode().getValue().name());
        old.addProperty("particles", options.getParticles().getValue().name());
        old.addProperty("graphics", options.getGraphicsMode().getValue().name());
        Config.backup = old;

        int level = Module.FPS_BOOST.option;
        int view = new int[]{10, 7, 4}[level];
        options.getViewDistance().setValue(Math.min(options.getViewDistance().getValue(), view));
        options.getEntityShadows().setValue(false);
        options.getBiomeBlendRadius().setValue(0);
        options.getEnableVsync().setValue(false);
        options.getMaxFps().setValue(260);
        options.getMenuBackgroundBlurriness().setValue(0);
        set(options.getCloudRenderMode(), "OFF");
        set(options.getParticles(), level == 0 ? "DECREASED" : "MINIMAL");
        if (level > 0) {
            set(options.getGraphicsMode(), "FAST");
            options.getAo().setValue(false);
            options.getSimulationDistance().setValue(5);
        }
        if (level == 2) options.getEntityDistanceScaling().setValue(0.75);
    }

    private static void restore(GameOptions options, JsonObject old) {
        options.getViewDistance().setValue(old.get("view").getAsInt());
        options.getEntityShadows().setValue(old.get("shadows").getAsBoolean());
        options.getBiomeBlendRadius().setValue(old.get("blend").getAsInt());
        options.getAo().setValue(old.get("ao").getAsBoolean());
        options.getEnableVsync().setValue(old.get("vsync").getAsBoolean());
        options.getCloudRenderMode().setValue(Enum.valueOf(
                options.getCloudRenderMode().getValue().getDeclaringClass(), old.get("clouds").getAsString()));
        // этих пунктов нет в настройках, сохранённых прошлой версией
        if (old.has("simulation")) options.getSimulationDistance().setValue(old.get("simulation").getAsInt());
        if (old.has("maxfps")) options.getMaxFps().setValue(old.get("maxfps").getAsInt());
        if (old.has("blur")) options.getMenuBackgroundBlurriness().setValue(old.get("blur").getAsInt());
        if (old.has("distance")) options.getEntityDistanceScaling().setValue(old.get("distance").getAsDouble());
        if (old.has("particles")) set(options.getParticles(), old.get("particles").getAsString());
        if (old.has("graphics")) set(options.getGraphicsMode(), old.get("graphics").getAsString());
    }
}
