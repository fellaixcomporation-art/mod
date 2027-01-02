package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

/** Пока держите клавишу, крутится только камера, а игрок смотрит как смотрел. */
public final class FreeLook {
    public static boolean active;
    public static float yaw;
    public static float pitch;
    private static Perspective previous;

    public static void tick(MinecraftClient client) {
        boolean held = Module.FREE_LOOK.enabled && client.player != null && client.currentScreen == null
                && RwVisual.freeLookKey.isPressed();
        if (held && !active) {
            yaw = client.player.getYaw();
            pitch = client.player.getPitch();
            previous = client.options.getPerspective();
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            active = true;
        } else if (!held && active) {
            client.options.setPerspective(previous);
            active = false;
        }
    }

    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }
}
