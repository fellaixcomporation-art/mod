package ru.rwvisual;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;

/** Когда действует своё небо. */
public final class Sky {
    /** Под водой, в лаве, снегу, при слепоте и темноте всё остаётся игровым. */
    public static boolean active() {
        if (!Module.CUSTOM_SKY.enabled) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.hasStatusEffect(StatusEffects.BLINDNESS)
                || client.player.hasStatusEffect(StatusEffects.DARKNESS)) return false;
        return client.gameRenderer.getCamera().getSubmersionType() == CameraSubmersionType.NONE;
    }

    public static float red(int rgb) {
        return ((rgb >> 16) & 255) / 255f;
    }

    public static float green(int rgb) {
        return ((rgb >> 8) & 255) / 255f;
    }

    public static float blue(int rgb) {
        return (rgb & 255) / 255f;
    }
}
