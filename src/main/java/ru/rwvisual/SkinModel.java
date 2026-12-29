package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Персонаж, выглядывающий снизу экрана: видна верхняя половина, голова следит за мышкой. */
public final class SkinModel {
    private static PlayerEntityModel wide;
    private static PlayerEntityModel thin;

    /** pixel - сколько точек экрана занимает один пиксель скина. */
    public static void draw(DrawContext ctx, SkinTextures skin, float x, float bottom, float pixel,
                            int mouseX, int mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean slim = skin.model() == SkinTextures.Model.SLIM;
        if (wide == null) {
            wide = new PlayerEntityModel(client.getLoadedEntityModels().getModelPart(EntityModelLayers.PLAYER), false);
            thin = new PlayerEntityModel(client.getLoadedEntityModels()
                    .getModelPart(EntityModelLayers.PLAYER_SLIM), true);
        }
        PlayerEntityModel model = slim ? thin : wide;

        // талия на нижнем краю экрана, ноги остаются за ним; лёгкое "дыхание"
        float neck = bottom - 12f * pixel + (float) Math.sin(System.currentTimeMillis() / 700.0) * pixel * 0.4f;
        float headY = neck - 4f * pixel;
        // знак минус: ось Z отражена, как в окне инвентаря
        model.head.yaw = -(float) Math.atan((mouseX - x) / (20f * pixel)) * 0.75f;
        model.head.pitch = (float) Math.atan((mouseY - headY) / (20f * pixel)) * 0.6f;

        ctx.draw();
        DiffuseLighting.enableGuiDepthLighting();
        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack matrices = ctx.getMatrices();
        matrices.push();
        matrices.translate(x, neck, 200f);
        matrices.scale(pixel * 16f, pixel * 16f, -pixel * 16f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(model.head.yaw * 10f));
        model.render(matrices, consumers.getBuffer(RenderLayer.getEntityTranslucent(skin.texture())),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
        consumers.draw();
        matrices.pop();
    }
}
