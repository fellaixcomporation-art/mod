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
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Мастерская: слева персонаж в пустоте, справа примерка визуалов и косметики. */
public class WorkshopScreen extends Screen {
    private static final Module[] SELF = {Module.WINGS, Module.CHINA_HAT, Module.HALO, Module.STARS_RING,
            Module.AURA, Module.ORBIT, Module.HELIX, Module.GYRO, Module.TRAIL, Module.JUMP_CIRCLE,
            Module.SAKURA, Module.AMBIENT};
    private static final Module[] ENEMY = {Module.TARGET_SQUARE, Module.TARGET_RING, Module.TARGET_HUD,
            Module.HIT_PARTICLES, Module.HIT_MARKER, Module.KILL_EFFECT, Module.LIGHTNING};
    private static final float TILT = 0.2f;
    private static final long JUMP_EVERY = 1600;
    private static final long JUMP_TIME = 600;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    /** Персонаж на сцене: сдвиг вбок, высота прыжка и поворот тела. */
    private record Actor(float offset, float lift, float yaw) {}

    private static final Actor FLOOR = new Actor(0f, 0f, 0f);

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private PlayerEntityModel wide;
    private PlayerEntityModel thin;
    private boolean cosmetics;
    /** null - вся косметика. */
    private Cosmetics.Slot slot;
    /** 0 - все визуалы, 1 - на себе, 2 - на противнике. */
    private int group;
    private boolean showEnemy;
    private int page;
    private int pages = 1;
    private float angle = 0.4f;
    /** Плавные величины: масштаб камеры и появление противника. */
    private float zoom;
    private float duo;
    private float dt;
    private boolean dragging;
    private long touched;
    private long jumpStart;
    private long attackStart;
    private long hitTime;
    private long killTime;
    private float health = 20f;
    private boolean struck;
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
    private float[] project(Actor actor, float x, float y, float z, float cx, float feet, float k) {
        float bc = (float) Math.cos(actor.yaw());
        float bs = (float) Math.sin(actor.yaw());
        float px = x * bc - z * bs + actor.offset();
        float pz = z * bc + x * bs;
        float py = y + actor.lift();
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        float side = -px * cos + pz * sin;
        float near = px * sin + pz * cos;
        float tc = (float) Math.cos(TILT);
        float ts = (float) Math.sin(TILT);
        // камера чуть сверху: ближние точки опускаются
        return new float[]{cx + side * k, feet + (-py * tc + near * ts) * k, 300f + (near * tc + py * ts) * k};
    }

    /** Матрица для эффектов из игры: блоки мира переводятся в точки экрана. */
    private Matrix4f world(DrawContext ctx, Actor actor, float cx, float feet, float k) {
        float unit = 0.9375f / 16f;
        float[] zero = project(actor, 0, 0, 0, cx, feet, k);
        float[] ax = project(actor, -1f / unit, 0, 0, cx, feet, k);
        float[] ay = project(actor, 0, 1f / unit, 0, cx, feet, k);
        float[] az = project(actor, 0, 0, 1f / unit, cx, feet, k);
        Matrix4f matrix = new Matrix4f(
                ax[0] - zero[0], ax[1] - zero[1], ax[2] - zero[2], 0f,
                ay[0] - zero[0], ay[1] - zero[1], ay[2] - zero[2], 0f,
                az[0] - zero[0], az[1] - zero[1], az[2] - zero[2], 0f,
                zero[0], zero[1], zero[2], 1f);
        return new Matrix4f(ctx.getMatrices().peek().getPositionMatrix()).mul(matrix);
    }

    private Vec3d right(Actor actor) {
        float a = angle + actor.yaw();
        return new Vec3d(Math.cos(a), 0, Math.sin(a));
    }

    private static boolean anyEnemy() {
        for (Module m : ENEMY) {
            if (m.enabled) return true;
        }
        return false;
    }

    private boolean duel() {
        return !cosmetics && showEnemy && anyEnemy();
    }

    private void stage(DrawContext ctx, int left, int right) {
        long now = System.currentTimeMillis();
        boolean duel = duel();
        duo = Anim.approach(duo, duel ? 1f : 0f, 5f, dt);

        // прыжок показываем, только когда включена волна при прыжке
        float jump = 0f;
        float air = (now - jumpStart) / (float) JUMP_TIME;
        if (!cosmetics && Module.JUMP_CIRCLE.enabled) {
            if (now - jumpStart >= JUMP_EVERY) {
                jumpStart = now;
                WorldFx.jump(Vec3d.ZERO);
                air = 0f;
            }
            if (air < 1f) jump = (float) Math.sin(Math.PI * air);
        }

        // камера плавно отъезжает, когда появляется второй игрок или прыжок
        float needW = duel ? 84f : 52f;
        float needH = !cosmetics && Module.JUMP_CIRCLE.enabled ? 66f : 48f;
        float target = Math.min((height - 50) / needH, (right - left) / needW);
        zoom = zoom == 0f ? target : Anim.approach(zoom, target, 4f, dt);
        float k = zoom;
        float cx = (left + right) / 2f;
        float feet = height - 34f;

        Actor me = new Actor(15f * duo, 19f * jump, 0.75f * duo);
        float push = Math.max(0f, 1f - (now - hitTime) / 200f);
        Actor enemy = new Actor(-15f - 25f * (1f - duo) - 2f * push, 0f, -0.75f * duo);

        // бой: раз в секунду удар, после нескольких ударов противник побеждён
        if (health <= 0f && now - killTime > 1300) health = 20f;
        boolean alive = health > 0f;
        float swing = 0f;
        if (duel && duo > 0.9f && alive) {
            if (now - attackStart > 900) {
                attackStart = now;
                struck = false;
            }
            float part = (now - attackStart) / 300f;
            if (part < 1f) swing = (float) Math.sin(Math.PI * part);
            if (!struck && part >= 0.5f) {
                struck = true;
                hitTime = now;
                WorldFx.burst(new Vec3d(0, 1.1, 0.15));
                health -= 4f;
                if (health <= 0f) {
                    killTime = now;
                    WorldFx.kill(Vec3d.ZERO);
                }
            }
        }
        alive = health > 0f;

        List<float[][]> faces = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        // разметка пола из белых квадратиков
        for (int i = -6; i <= 6; i++) {
            for (int j = -6; j <= 6; j++) {
                float dist = (float) Math.sqrt(i * i + j * j);
                if (dist > 4.6f + 1.6f * duo) continue;
                int color = Config.alpha(0xFFFFFF, Math.max(0.06f, 0.75f - dist * 0.12f));
                float x = i * 6f;
                float z = j * 6f;
                float[][] tile = {{x - 1, -0.3f, z - 1}, {x + 1, -0.3f, z - 1}, {x + 1, -0.3f, z + 1},
                        {x - 1, -0.3f, z + 1}};
                faces.add(screen(FLOOR, tile, cx, feet, k));
                colors.add(color);
            }
        }
        float time = now % 100000 / 1000f;
        float headYaw = 0.35f * (float) Math.sin(time * 0.7f) * (1f - duo);
        Cosmetics.Sink sink = (corners, color) -> {
            faces.add(screen(me, corners, cx, feet, k));
            colors.add(color);
        };
        for (String id : Cosmetics.EQUIPPED) {
            Cosmetics.Item item = Cosmetics.byId(id);
            if (item != null) Cosmetics.build(item, time, headYaw, 0f, 0f, sink);
        }

        drawSkin(ctx, Skins.current(), me, cx, feet, k, headYaw, jump, swing, false);
        if (duo > 0.05f && alive) {
            drawSkin(ctx, DefaultSkinHelper.getSkinTextures(new UUID(0L, 7L)), enemy, cx, feet, k, 0f, 0f, 0f,
                    now - hitTime < 200);
        }

        ctx.draw(consumers -> {
            VertexConsumer buffer = consumers.getBuffer(RenderLayer.getGui());
            Matrix4f identity = ctx.getMatrices().peek().getPositionMatrix();
            for (int f = 0; f < faces.size(); f++) {
                float[][] p = faces.get(f);
                int color = colors.get(f);
                for (int i = 0; i < 4; i++) buffer.vertex(identity, p[i][0], p[i][1], p[i][2]).color(color);
                for (int i = 3; i >= 0; i--) buffer.vertex(identity, p[i][0], p[i][1], p[i][2]).color(color);
            }
        });

        // визуалы рисуются тем же кодом, что и в игре
        Actor ground = new Actor(me.offset(), 0f, me.yaw());
        ctx.draw(consumers -> WorldFx.previewGround(consumers.getBuffer(RenderLayer.getDebugQuads()),
                world(ctx, ground, cx, feet, k), right(ground)));
        ctx.draw(consumers -> WorldFx.previewSelf(consumers.getBuffer(RenderLayer.getDebugQuads()),
                world(ctx, me, cx, feet, k), right(me)));
        if (duo > 0.05f) {
            boolean shown = alive;
            ctx.draw(consumers -> WorldFx.previewEnemy(consumers.getBuffer(RenderLayer.getDebugQuads()),
                    world(ctx, enemy, cx, feet, k), right(enemy), shown));
        }

        if (duel && duo > 0.6f) overlay(ctx, enemy, cx, feet, k, left, right, alive, now);
    }

    /** Плоские элементы: квадрат на цели, метка попадания и панель цели. */
    private void overlay(DrawContext ctx, Actor enemy, float cx, float feet, float k, int left, int right,
                         boolean alive, long now) {
        float[] chest = project(enemy, 0, 17, 0, cx, feet, k);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 1500f);
        if (Module.TARGET_SQUARE.enabled && alive) {
            Hud.squareShape(ctx, chest[0], chest[1], (int) (10 * k * Module.TARGET_SQUARE.size));
        }
        if (Module.HIT_MARKER.enabled && now - hitTime < 250) Hud.marker(ctx, chest[0], chest[1]);
        if (Module.TARGET_HUD.enabled) {
            int x = Math.min(right - 94, (int) chest[0] - 45);
            int y = height - 30;
            Ui.round(ctx, x, y, 90, 26, 6, 0xE0151320);
            Ui.draw(ctx, "Противник", x + 6, y + 4, 0xFFFFFFFF);
            Ui.draw(ctx, (int) Math.max(0f, health) + " HP", x + 6, y + 14, 0xFFBBBBCC);
            Ui.round(ctx, x + 40, y + 16, 44, 3, 1.5f, 0x40FFFFFF);
            Ui.round(ctx, x + 40, y + 16, 44 * Math.max(0f, health) / 20f, 3, 1.5f, Config.of(Module.TARGET_HUD));
        }
        ctx.getMatrices().pop();
    }

    private float[][] screen(Actor actor, float[][] corners, float cx, float feet, float k) {
        float[][] out = new float[4][];
        for (int i = 0; i < 4; i++) {
            out[i] = project(actor, corners[i][0], corners[i][1], corners[i][2], cx, feet, k);
        }
        return out;
    }

    private void drawSkin(DrawContext ctx, SkinTextures skin, Actor actor, float cx, float feet, float k,
                          float headYaw, float jump, float swing, boolean hurt) {
        boolean slim = skin.model() == SkinTextures.Model.SLIM;
        if (wide == null) {
            wide = new PlayerEntityModel(client.getLoadedEntityModels().getModelPart(EntityModelLayers.PLAYER), false);
            thin = new PlayerEntityModel(client.getLoadedEntityModels()
                    .getModelPart(EntityModelLayers.PLAYER_SLIM), true);
        }
        PlayerEntityModel model = slim ? thin : wide;
        model.head.yaw = headYaw;
        model.head.pitch = 0f;
        // поза задаётся каждый раз: модель общая для обоих игроков
        model.rightArm.pitch = -0.9f * jump - 1.6f * swing;
        model.leftArm.pitch = -0.9f * jump;
        model.rightLeg.pitch = -0.6f * jump;
        model.leftLeg.pitch = 0.4f * jump;
        // оси модели: x вправо по экрану, y вниз, начало в шее (24 пикселя над ступнями)
        float[] origin = project(actor, 0, 24, 0, cx, feet, k);
        float[] mx = project(actor, -16, 24, 0, cx, feet, k);
        float[] my = project(actor, 0, 8, 0, cx, feet, k);
        float[] mz = project(actor, 0, 24, -16, cx, feet, k);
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
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.getUv(0f, hurt));
        consumers.draw();
        matrices.pop();
    }

    /** Колонка слева: что сейчас надето или включено. */
    private void activeList(DrawContext ctx, int w, int mouseX, int mouseY) {
        List<String> names = new ArrayList<>();
        List<Runnable> remove = new ArrayList<>();
        if (cosmetics) {
            for (String id : Cosmetics.EQUIPPED) {
                Cosmetics.Item item = Cosmetics.byId(id);
                if (item == null) continue;
                names.add(item.name);
                remove.add(() -> Cosmetics.toggle(item));
            }
        } else {
            for (Module[] list : new Module[][]{SELF, ENEMY}) {
                for (Module m : list) {
                    if (!m.enabled) continue;
                    names.add(m.title);
                    remove.add(() -> m.enabled = false);
                }
            }
        }
        int rows = Math.max(1, (height - 80) / 14);
        int shown = Math.min(rows, names.size());
        int h = 20 + Math.max(1, shown) * 14 + (names.size() > shown ? 12 : 0);
        Ui.round(ctx, 4, 24, w, h, 7, 0xD0181624);
        Ui.draw(ctx, cosmetics ? "Надето" : "Активно", 10, 30, Config.accent());
        if (names.isEmpty()) Ui.draw(ctx, "Пусто", 10, 44, 0xFF77758A);
        for (int i = 0; i < shown; i++) {
            int y = 41 + i * 14;
            Hit hit = new Hit(6, y, w - 4, 13, remove.get(i));
            boolean over = hit.has(mouseX, mouseY);
            if (over) Ui.round(ctx, 6, y, w - 4, 13, 4, 0xFF3A3650);
            Ui.draw(ctx, Ui.trim(names.get(i), w - 20), 10, y + 3, 0xFFFFFFFF);
            Ui.draw(ctx, "×", w - 5, y + 3, over ? 0xFFFF7777 : 0xFF77758A);
            hits.add(hit);
        }
        if (names.size() > shown) Ui.draw(ctx, "+" + (names.size() - shown), 10, 42 + shown * 14, 0xFF77758A);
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
        dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        if (!dragging && System.currentTimeMillis() - touched > 4000) {
            if (duel()) {
                // с двумя игроками камера только покачивается, чтобы они не закрывали друг друга
                float sway = 0.25f * (float) Math.sin(System.currentTimeMillis() % 1_000_000 / 1800.0);
                float turns = Math.round((angle - sway) / (float) (Math.PI * 2));
                angle = Anim.approach(angle, sway + turns * (float) (Math.PI * 2), 3f, dt);
            } else {
                angle += dt * 0.35f;
            }
        }

        int half = width / 2;
        int listW = Math.max(68, Math.min(104, half / 3));
        ctx.enableScissor(0, 0, half, height);
        stage(ctx, listW + 6, half);
        ctx.disableScissor();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 1800f);
        Ui.center(ctx, "Мастерская", half / 2, 8, 0xFFFFFFFF);
        activeList(ctx, listW, mouseX, mouseY);
        ctx.getMatrices().pop();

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

        int tabW = (w - 6) / 3;
        int top;
        List<Cosmetics.Item> items = Cosmetics.ALL.stream()
                .filter(item -> slot == null || item.slot == slot).toList();
        Module[] visuals = visuals();
        if (cosmetics) {
            Cosmetics.Slot[] slots = Cosmetics.Slot.values();
            for (int i = 0; i <= slots.length; i++) {
                Cosmetics.Slot value = i == 0 ? null : slots[i - 1];
                chip(ctx, x + i % 3 * (tabW + 3), 28 + i / 3 * 17, tabW, 14, value == null ? "Все" : value.title,
                        slot == value, mouseX, mouseY, () -> {
                            slot = value;
                            page = 0;
                        });
            }
            top = 28 + (slots.length + 3) / 3 * 17 + 2;
        } else {
            String[] names = {"Все", "На себе", "На врага"};
            for (int i = 0; i < 3; i++) {
                int value = i;
                chip(ctx, x + i * (tabW + 3), 28, tabW, 14, names[i], group == value, mouseX, mouseY, () -> {
                    group = value;
                    page = 0;
                    if (value != 0) showEnemy = value == 2;
                });
            }
            top = 47;
        }

        int count = cosmetics ? items.size() : visuals.length;
        int rowH = cosmetics ? 30 : 34;
        int rows = Math.max(1, (height - 26 - top) / (rowH + 3));
        int perPage = rows * 2;
        pages = Math.max(1, (count + perPage - 1) / perPage);
        page = Math.floorMod(page, pages);
        int cardW = (w - 4) / 2;
        for (int i = 0; i < perPage && page * perPage + i < count; i++) {
            int cx = x + i % 2 * (cardW + 4);
            int cy = top + i / 2 * (rowH + 3);
            if (cosmetics) cosmeticCard(ctx, items.get(page * perPage + i), cx, cy, cardW, rowH, mouseX, mouseY);
            else visualCard(ctx, visuals[page * perPage + i], cx, cy, cardW, rowH, mouseX, mouseY);
        }

        int bottom = height - 22;
        chip(ctx, x, bottom, 22, 16, "<", false, mouseX, mouseY, () -> page--);
        chip(ctx, x + 26, bottom, 22, 16, ">", false, mouseX, mouseY, () -> page++);
        Ui.draw(ctx, (page + 1) + " / " + pages, x + 54, bottom + 4, 0xFF9C9AAE);
        chip(ctx, x + w - 56, bottom, 56, 16, "Назад", false, mouseX, mouseY, this::close);
        Snow.fall(ctx, width, height, 60);
    }

    private Module[] visuals() {
        if (group == 1) return SELF;
        if (group == 2) return ENEMY;
        Module[] all = Arrays.copyOf(SELF, SELF.length + ENEMY.length);
        System.arraycopy(ENEMY, 0, all, SELF.length, ENEMY.length);
        return all;
    }

    private void toggle(Module m) {
        m.enabled = !m.enabled;
        if (!m.enabled) return;
        boolean enemy = Arrays.asList(ENEMY).contains(m);
        if (enemy) {
            showEnemy = true;
            health = m == Module.KILL_EFFECT || m == Module.LIGHTNING ? 4f : 20f;
            killTime = 0;
        } else {
            // свой визуал лучше видно крупным планом
            showEnemy = false;
        }
        if (m == Module.JUMP_CIRCLE) jumpStart = 0;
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
        chip(ctx, x + 4, by, 34, 13, m.enabled ? "Вкл" : "Выкл", false, mx, my, () -> toggle(m));
        chip(ctx, x + 41, by, 18, 13, "⚙", false, mx, my, () -> client.setScreen(new SettingsScreen(m, this)));
        if (m.options.length > 0 && w > 90) {
            chip(ctx, x + 62, by, w - 66, 13, m.options[m.option], false, mx, my,
                    () -> m.option = (m.option + 1) % m.options.length);
        }
        // нажатие по самой карточке тоже включает и выключает
        hits.add(new Hit(x, y, w, h, () -> toggle(m)));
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
