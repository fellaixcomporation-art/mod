package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Картинка вещи в меню: серый манекен и кубики косметики под нужным углом. */
public final class CosmeticPreview {
    private record Face(float[] xy, float depth, int color) {}

    public static void draw(DrawContext ctx, List<Cosmetics.Item> items, float cx, float cy, float centerY,
                            float scale, float angle) {
        List<Face> faces = new ArrayList<>();
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        Cosmetics.Sink sink = (corners, color) -> {
            float[] xy = new float[8];
            float depth = 0;
            for (int i = 0; i < 4; i++) {
                float x = corners[i][0];
                float y = corners[i][1];
                float z = corners[i][2];
                // спереди правая рука игрока видна слева
                float away = x * sin + z * cos;
                xy[i * 2] = cx + (-x * cos + z * sin) * scale;
                xy[i * 2 + 1] = cy - (y - centerY) * scale + away * scale * 0.18f;
                depth += away;
            }
            faces.add(new Face(xy, depth / 4f, color));
        };
        box(sink, -4, 24, -4, 8, 8, 8, 0x8A8798);
        box(sink, -4, 12, -2, 8, 12, 4, 0x625F73);
        box(sink, -8, 12, -2, 4, 12, 4, 0x757286);
        box(sink, 4, 12, -2, 4, 12, 4, 0x757286);
        box(sink, -4, 0, -2, 8, 12, 4, 0x4B4960);
        float time = System.currentTimeMillis() % 100000 / 1000f;
        for (Cosmetics.Item item : items) Cosmetics.build(item, time, 0f, 0f, 0f, sink);

        // дальние грани рисуем первыми
        faces.sort((a, b) -> Float.compare(a.depth, b.depth));
        ctx.draw(consumers -> {
            VertexConsumer buffer = consumers.getBuffer(RenderLayer.getGui());
            Matrix4f matrix = ctx.getMatrices().peek().getPositionMatrix();
            for (Face face : faces) {
                float z = 100f + face.depth;
                for (int i = 0; i < 4; i++) buffer.vertex(matrix, face.xy[i * 2], face.xy[i * 2 + 1], z).color(face.color);
                // и в обратном порядке, чтобы грань не отсеклась
                for (int i = 3; i >= 0; i--) buffer.vertex(matrix, face.xy[i * 2], face.xy[i * 2 + 1], z).color(face.color);
            }
        });
    }

    private static void box(Cosmetics.Sink sink, float x, float y, float z, float w, float h, float d, int rgb) {
        float[][] p = {{x, y, z}, {x + w, y, z}, {x + w, y + h, z}, {x, y + h, z},
                {x, y, z + d}, {x + w, y, z + d}, {x + w, y + h, z + d}, {x, y + h, z + d}};
        int[][] faces = {{3, 2, 6, 7}, {4, 7, 6, 5}, {0, 1, 2, 3}, {1, 5, 6, 2}, {0, 3, 7, 4}};
        float[] shade = {1f, 0.88f, 0.8f, 0.7f, 0.7f};
        for (int f = 0; f < faces.length; f++) {
            float k = shade[f];
            int color = 0xFF000000 | ((int) (((rgb >> 16) & 255) * k) << 16) | ((int) (((rgb >> 8) & 255) * k) << 8)
                    | (int) ((rgb & 255) * k);
            sink.face(new float[][]{p[faces[f][0]], p[faces[f][1]], p[faces[f][2]], p[faces[f][3]]}, color);
        }
    }
}
