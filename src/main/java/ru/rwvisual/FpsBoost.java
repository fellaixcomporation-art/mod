package ru.rwvisual;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;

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

    private static void apply(GameOptions options) {
        JsonObject old = new JsonObject();
        old.addProperty("level", Module.FPS_BOOST.option);
        old.addProperty("view", options.getViewDistance().getValue());
        old.addProperty("shadows", options.getEntityShadows().getValue());
        old.addProperty("blend", options.getBiomeBlendRadius().getValue());
        old.addProperty("ao", options.getAo().getValue());
        old.addProperty("vsync", options.getEnableVsync().getValue());
        old.addProperty("clouds", options.getCloudRenderMode().getValue().name());
        Config.backup = old;

        boolean strong = Module.FPS_BOOST.option == 1;
        options.getViewDistance().setValue(Math.min(options.getViewDistance().getValue(), strong ? 6 : 10));
        options.getEntityShadows().setValue(false);
        options.getBiomeBlendRadius().setValue(0);
        options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        options.getEnableVsync().setValue(false);
        if (strong) options.getAo().setValue(false);
    }

    private static void restore(GameOptions options, JsonObject old) {
        options.getViewDistance().setValue(old.get("view").getAsInt());
        options.getEntityShadows().setValue(old.get("shadows").getAsBoolean());
        options.getBiomeBlendRadius().setValue(old.get("blend").getAsInt());
        options.getAo().setValue(old.get("ao").getAsBoolean());
        options.getEnableVsync().setValue(old.get("vsync").getAsBoolean());
        options.getCloudRenderMode().setValue(CloudRenderMode.valueOf(old.get("clouds").getAsString()));
    }
}
