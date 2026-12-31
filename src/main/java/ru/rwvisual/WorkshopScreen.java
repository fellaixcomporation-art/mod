package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Мастерская: слева персонаж в пустоте, справа примерка визуалов и косметики. */
public class WorkshopScreen extends Screen {
    private static final Module[] VISUALS = {Module.WINGS, Module.CHINA_HAT, Module.HALO, Module.STARS_RING,
            Module.AURA, Module.ORBIT, Module.HELIX, Module.GYRO, Module.TRAIL, Module.JUMP_CIRCLE,
            Module.SAKURA, Module.AMBIENT};
    private static final float TILT = 0.2f;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private PlayerEntityModel wide;
    private PlayerEntityModel thin;
    private boolean cosmetics;
    private int page;
    private float angle = 0.4f;
    private boolean dragging;
    private long touched;
    private long lastJump;
    private long lastFrame = System.nanoTime();

    public WorkshopScreen(Screen parent) {
        super(Text.literal("MinusVisual"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, -2000f);
        ctx.fill(0, 0, width / 2, height, 0xFF000000);
        ctx.fill(width / 2, 0, width, height, 0xFF100F18);
        ctx.fill(width / 2, 0, width / 2 + 1, height, Config.accent());
        ctx.getMatrices().pop();
    }

    /** Точка персонажа (пиксели модели: x вправо, y вверх, z вперёд) на экране. */
    private float[] project(float x, float y, float z, float cx, float feet, float k) {
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        float side = -x * cos + z * sin;
        float near = x * sin + z * cos;
        float tc = (float) Math.cos(TILT);
        float ts = (float) Math.sin(TILT);
        // камера чуть сверху: ближние точки опускаются
        return new float[]{cx + side * k, feet + (-y * tc + near * ts) * k, 200f + (near * tc + y * ts) * k};
    }

    private void stage(DrawContext ctx, float cx, float feet, float k, int mouseX) {
        List<float[][]> faces = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        // разметка пола из белых квадратиков
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                float dist = (float) Math.sqrt(i * i + j * j);
                if (dist > 4.6f) continue;
                int color = Config.alpha(0xFFFFFF, Math.max(0.06f, 0.75f - dist * 0.15f));
                float x = i * 6f;
                float z = j * 6f;
                faces.add(new float[][]{{x - 1, -0.3f, z - 1}, {x + 1, -0.3f, z - 1}, {x + 1, -0.3f, z + 1},
                        {x - 1, -0.3f, z + 1}});
                colors.add(color);
            }
        }
        float time = System.currentTimeMillis() % 100000 / 1000f;
        float headYaw = 0.35f * (float) Math.sin(time * 0.7f);
        Cosmetics.Sink sink = (corners, color) -> {
            faces.add(corners);
            colors.add(color);
        };
        for (String id : Cosmetics.EQUIPPED) {
            Cosmetics.Item item = Cosmetics.byId(id);
            if (item != null) Cosmetics.build(item, time, headYaw, 0f, 0f, sink);
        }

        drawSkin(ctx, cx, feet, k, headYaw);

        long now = System.currentTimeMillis();
        if (now - lastJump > 1400) {
            lastJump = now;
            WorldFx.jump(Vec3d.ZERO);
        }
        ctx.draw(consumers -> {
            VertexConsumer buffer = consumers.getBuffer(RenderLayer.getGui());
            Matrix4f identity = ctx.getMatrices().peek().getPositionMatrix();
            for (int f = 0; f < faces.size(); f++) {
                float[][] quad = faces.get(f);
                int color = colors.get(f);
                float[][] p = new float[4][];
                for (int i = 0; i < 4; i++) p[i] = project(quad[i][0], quad[i][1], quad[i][2], cx, feet, k);
                for (int i = 0; i < 4; i++) buffer.vertex(identity, p[i][0], p[i][1], p[i][2]).color(color);
                for (int i = 3; i >= 0; i--) buffer.vertex(identity, p[i][0], p[i][1], p[i][2]).color(color);
            }
        });

        // визуалы рисуем тем же кодом, что и в игре: переводим блоки мира в точки экрана
        float unit = 0.9375f / 16f;
        float[] zero = project(0, 0, 0, cx, feet, k);
        float[] ax = project(-1f / unit, 0, 0, cx, feet, k);
        float[] ay = project(0, 1f / unit, 0, cx, feet, k);
        float[] az = project(0, 0, 1f / unit, cx, feet, k);
        Matrix4f world = new Matrix4f(
                ax[0] - zero[0], ax[1] - zero[1], ax[2] - zero[2], 0f,
                ay[0] - zero[0], ay[1] - zero[1], ay[2] - zero[2], 0f,
                az[0] - zero[0], az[1] - zero[1], az[2] - zero[2], 0f,
                zero[0], zero[1], zero[2], 1f);
        Vec3d right = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
        ctx.draw(consumers -> WorldFx.preview(consumers.getBuffer(RenderLayer.getDebugQuads()),
                new Matrix4f(ctx.getMatrices().peek().getPositionMatrix()).mul(world), right));
    }

    private void drawSkin(DrawContext ctx, float cx, float feet, float k, float headYaw) {
        SkinTextures skin = Skins.current();
        boolean slim = skin.model() == SkinTextures.Model.SLIM;
        if (wide == null) {
            wide = new PlayerEntityModel(client.getLoadedEntityModels().getModelPart(EntityModelLayers.PLAYER), false);
            thin = new PlayerEntityModel(client.getLoadedEntityModels()
                    .getModelPart(EntityModelLayers.PLAYER_SLIM), true);
        }
        PlayerEntityModel model = slim ? thin : wide;
        model.head.yaw = headYaw;
        model.head.pitch = 0f;
        // оси модели: x вправо по экрану, y вниз, начало в шее (24 пикселя над ступнями)
        float[] origin = project(0, 24, 0, cx, feet, k);
        float[] mx = project(-16, 24, 0, cx, feet, k);
        float[] my = project(0, 8, 0, cx, feet, k);
        float[] mz = project(0, 24, -16, cx, feet, k);
        Matrix4f matrix = new Matrix4f(
                mx[0] - origin[0], mx[1] - origin[1], mx[2] - origin[2], 0f,
                my[0] - origin[0], my[1] - origin[1], my[2] - origin[2], 0f,
                mz[0] - origin[0], mz[1] - origin[1], mz[2] - origin[2], 0f,
                origin[0], origin[1], origin[2], 1f);
        ctx.draw();
        DiffuseLighting.enableGuiDepthLighting();
        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack matrices = ctx.getMatrices();
        matrices.push();
        matrices.multiplyPositionMatrix(matrix);
        model.render(matrices, consumers.getBuffer(RenderLayer.getEntityTranslucent(skin.texture())),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
        consumers.draw();
        matrices.pop();
    }

    private void chip(DrawContext ctx, int x, int y, int w, int h, String text, boolean active, int mx, int my,
                      Runnable action) {
        Hit hit = new Hit(x, y, w, h, action);
        Ui.round(ctx, x, y, w, h, 6, active ? Config.accent() : hit.has(mx, my) ? 0xFF3A3650 : 0xFF232033);
        Snow.cap(ctx, x, y, w);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(hit);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        hits.clear();
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        if (!dragging && System.currentTimeMillis() - touched > 4000) angle += dt * 0.35f;

        int half = width / 2;
        float k = Math.min((height - 60) / 48f, half / 52f);
        ctx.enableScissor(0, 0, half, height);
        stage(ctx, half / 2f, height - 34f, k, mouseX);
        ctx.disableScissor();
        Ui.center(ctx, "Мастерская", half / 2, 8, 0xFFFFFFFF);
        Ui.center(ctx, "Тяните мышкой, чтобы повернуть", half / 2, height - 14, 0xFF66647A);

        int x = half + 8;
        int w = width - half - 16;
        chip(ctx, x, 6, (w - 4) / 2, 18, "Визуалы", !cosmetics, mouseX, mouseY, () -> {
            cosmetics = false;
            page = 0;
        });
        chip(ctx, x + (w - 4) / 2 + 4, 6, (w - 4) / 2, 18, "Косметика", cosmetics, mouseX, mouseY, () -> {
            cosmetics = true;
            page = 0;
        });
        int count = cosmetics ? Cosmetics.ALL.size() : VISUALS.length;
        int rowH = cosmetics ? 30 : 34;
        int rows = Math.max(1, (height - 58) / (rowH + 3));
        int perPage = rows * 2;
        int pages = Math.max(1, (count + perPage - 1) / perPage);
        page = Math.floorMod(page, pages);
        int cardW = (w - 4) / 2;
        for (int i = 0; i < perPage && page * perPage + i < count; i++) {
            int cx = x + i % 2 * (cardW + 4);
            int cy = 29 + i / 2 * (rowH + 3);
            if (cosmetics) cosmeticCard(ctx, Cosmetics.ALL.get(page * perPage + i), cx, cy, cardW, rowH, mouseX, mouseY);
            else visualCard(ctx, VISUALS[page * perPage + i], cx, cy, cardW, rowH, mouseX, mouseY);
        }

        int bottom = height - 22;
        chip(ctx, x, bottom, 22, 16, "<", false, mouseX, mouseY, () -> page--);
        chip(ctx, x + 26, bottom, 22, 16, ">", false, mouseX, mouseY, () -> page++);
        Ui.draw(ctx, (page + 1) + " / " + pages, x + 54, bottom + 4, 0xFF9C9AAE);
        chip(ctx, x + w - 56, bottom, 56, 16, "Назад", false, mouseX, mouseY, this::close);
        Snow.fall(ctx, width, height, 60);
    }

    private void cosmeticCard(DrawContext ctx, Cosmetics.Item item, int x, int y, int w, int h, int mx, int my) {
        boolean on = Cosmetics.EQUIPPED.contains(item.id);
        Hit hit = new Hit(x, y, w, h, () -> Cosmetics.toggle(item));
        Ui.round(ctx, x, y, w, h, 7, on ? Config.accent() : hit.has(mx, my) ? 0xFF3A3650 : 0xFF232033);
        Ui.draw(ctx, Ui.trim(item.name, w - 12), x + 6, y + h / 2 - 9, 0xFFFFFFFF);
        Ui.draw(ctx, item.slot.title, x + 6, y + h / 2 + 2, on ? 0xFFE8E6F5 : 0xFF77758A);
        hits.add(hit);
    }

    private void visualCard(DrawContext ctx, Module m, int x, int y, int w, int h, int mx, int my) {
        Ui.round(ctx, x, y, w, h, 7, m.enabled ? Config.alpha(Config.accent(), 0.75f) : 0xFF232033);
        Ui.draw(ctx, Ui.trim(m.title, w - 10), x + 6, y + 5, 0xFFFFFFFF);
        int by = y + h - 16;
        chip(ctx, x + 4, by, 34, 13, m.enabled ? "Вкл" : "Выкл", false, mx, my, () -> m.enabled = !m.enabled);
        chip(ctx, x + 41, by, 18, 13, "⚙", false, mx, my, () -> client.setScreen(new SettingsScreen(m, this)));
        if (m.options.length > 0 && w > 90) {
            chip(ctx, x + 62, by, w - 66, 13, m.options[m.option], false, mx, my,
                    () -> m.option = (m.option + 1) % m.options.length);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (Hit hit : hits) {
            if (hit.has(mx, my)) {
                hit.action.run();
                Config.save();
                return true;
            }
        }
        if (mx < width / 2.0) {
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            angle += (float) dx * 0.025f;
            touched = System.currentTimeMillis();
        }
        return dragging;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        page += vertical > 0 ? -1 : 1;
        return true;
    }

    @Override
    public void close() {
        WorldFx.clear();
        client.setScreen(parent);
    }
}
