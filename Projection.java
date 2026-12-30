package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** Переводит точку мира в точку на экране. */
public final class Projection {
    public record Point(float x, float y, double depth, double scale) {}

    public static Point project(Vec3d world, int width, int height) {
        MinecraftClient client = MinecraftClient.getInstance();
        Camera camera = client.gameRenderer.getCamera();
        Vec3d rel = world.subtract(camera.getPos());
        double yaw = Math.toRadians(camera.getYaw());
        double pitch = Math.toRadians(camera.getPitch());
        Vec3d forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(forward);
        double depth = rel.dotProduct(forward);
        if (depth < 0.2) return null;
        double fov = client.options.getFov().getValue();
        if (RwVisual.zooming()) fov /= RwVisual.zoomFactor();
        double scale = (height / 2.0) / Math.tan(Math.toRadians(fov) / 2);
        return new Point((float) (width / 2.0 + rel.dotProduct(right) / depth * scale),
                (float) (height / 2.0 - rel.dotProduct(up) / depth * scale), depth, scale);
    }
}
