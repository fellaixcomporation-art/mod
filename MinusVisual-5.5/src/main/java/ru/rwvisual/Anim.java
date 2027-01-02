package ru.rwvisual;

/** Плавные переходы, одинаковые при любом FPS. */
public final class Anim {
    public static float approach(float current, float target, float speed, float seconds) {
        return current + (target - current) * (1f - (float) Math.exp(-speed * seconds));
    }

    public static float easeOut(float t) {
        float k = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - k * k * k;
    }

    public static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = (a >>> shift) & 255;
            int to = (b >>> shift) & 255;
            result |= ((int) (from + (to - from) * t) & 255) << shift;
        }
        return result;
    }
}
