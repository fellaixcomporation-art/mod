package ru.rwvisual;

import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Свои 3D-эффекты. Рисуются с проверкой глубины, поэтому стены их закрывают. */
public final class WorldFx {
    private record Point(Vec3d pos, long time) {}
    private record Spark(Vec3d pos, Vec3d velocity, long time) {}

    private static final ArrayDeque<Point> TRAIL = new ArrayDeque<>();
    private static final List<Point> RINGS = new ArrayList<>();
    private static final List<Point> HITS = new ArrayList<>();
    private static final List<Point> BEAMS = new ArrayList<>();
    private static final List<Point> BOLTS = new ArrayList<>();
    private static final List<Point> STEPS = new ArrayList<>();
    private static final List<Spark> SPARKS = new ArrayList<>();
    private static final List<Vec3d> FLIES = new ArrayList<>();

    private static VertexConsumer buffer;
    private static Matrix4f matrix;
    private static Vec3d cam;
    private static Vec3d camRight;
    private static Vec3d camUp;
    /** Прозрачность текущего эффекта из настроек. */
    private static float fade = 1f;
    private static boolean left;
    /** Ширина области с лепестками и частицами вокруг; в мастерской меньше. */
    private static double area = 20;
    private static final java.util.Map<Long, Double> sides = new java.util.HashMap<>();
    private static final List<Schematics.Cell> GHOSTS = new ArrayList<>();

    public static void jump(Vec3d pos) {
        if (Module.JUMP_CIRCLE.enabled) RINGS.add(new Point(pos.add(0, 0.03, 0), System.currentTimeMillis()));
    }

    public static void hit(LivingEntity target) {
        if (!Module.HIT_PARTICLES.enabled) return;
        burst(target.getPos().add(0, target.getHeight() / 2, 0));
    }

    /** Эффект удара в заданной точке (нужен и мастерской). */
    public static void burst(Vec3d pos) {
        if (!Module.HIT_PARTICLES.enabled) return;
        long now = System.currentTimeMillis();
        if (Module.HIT_PARTICLES.option == 2) {
            HITS.add(new Point(pos, now));
            return;
        }
        for (int i = 0; i < 16 * Module.HIT_PARTICLES.amount; i++) {
            Vec3d velocity = new Vec3d(Math.random() - 0.5, Math.random() - 0.3, Math.random() - 0.5)
                    .normalize().multiply(1.2 + Math.random());
            SPARKS.add(new Spark(pos, velocity, now));
        }
    }

    public static void kill(Vec3d pos) {
        if (Module.KILL_EFFECT.enabled) BEAMS.add(new Point(pos, System.currentTimeMillis()));
        if (Module.LIGHTNING.enabled) BOLTS.add(new Point(pos, System.currentTimeMillis()));
    }

    public static void clear() {
        TRAIL.clear();
        RINGS.clear();
        HITS.clear();
        BEAMS.clear();
        BOLTS.clear();
        STEPS.clear();
        SPARKS.clear();
        FLIES.clear();
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (player == null || client.world == null || matrices == null || consumers == null) return;

        Camera camera = context.camera();
        float tickDelta = context.tickCounter().getTickDelta(true);
        cam = camera.getPos();
        double yaw = Math.toRadians(camera.getYaw());
        double pitch = Math.toRadians(camera.getPitch());
        Vec3d forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        camRight = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        camUp = camRight.crossProduct(forward);
        matrix = matrices.peek().getPositionMatrix();
        buffer = consumers.getBuffer(RenderLayer.getDebugQuads());

        boolean firstPerson = client.options.getPerspective().isFirstPerson();
        Vec3d feet = player.getLerpedPos(tickDelta);
        long now = System.currentTimeMillis();

        // когда вы сами в невидимости, украшения на вас не рисуются
        boolean hidden = player.isInvisible();
        if (hidden) {
            TRAIL.clear();
            STEPS.clear();
            RINGS.clear();
        }
        rings(now);
        sparks(now);
        beams(now);
        bolts(now);
        ambient(feet, now);
        meteors(feet, now);
        sakura(feet, now);
        if (Module.LIGHT_OVERLAY.enabled) spawnSpots(client, player);
        if (!hidden) {
            trail(feet, now, firstPerson);
            orbit(feet, now);
            aura(feet, now);
            helix(feet, now);
            gyro(feet, now);
            if (!firstPerson) starsRing(feet, player.getHeight(), now);
            footprints(player, feet, now);
            if (!firstPerson) {
                head(feet, player.getHeight());
                wings(feet, player.bodyYaw, now);
            }
        }
        // косметика из магазина; от первого лица - только то, что летает вокруг
        if (!hidden) cosmetics(player, tickDelta, firstPerson);
        if (Clone.get() != null) cosmetics(Clone.get(), tickDelta, false);
        // на клоне украшения видно и от первого лица
        if (Clone.get() != null) {
            Vec3d at = Clone.get().getLerpedPos(tickDelta);
            head(at, Clone.get().getHeight());
            wings(at, Clone.get().bodyYaw, now);
            orbit(at, now);
            aura(at, now);
            helix(at, now);
            gyro(at, now);
        }
        LivingEntity target = Seen.target(client);
        if (target != null && Module.TARGET_RING.enabled) {
            targetRing(target.getLerpedPos(tickDelta), target.getWidth(), target.getHeight(), now);
        }
        if (Module.BLOCK_OVERLAY.enabled) block(client);
        if (Module.PREDICT.enabled) pearl(client, player, tickDelta);
        helper(client, player, tickDelta);
        if (Module.WAYPOINTS.enabled) marks();
        schematic(client);

        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(RenderLayer.getDebugQuads());
        }
        // модели блоков рисуются после своих фигур: у них другие слои
        ghosts(client, matrices, consumers);
    }

    private static void cosmetics(net.minecraft.client.network.AbstractClientPlayerEntity who, float tickDelta,
                                  boolean firstPerson) {
        if (Cosmetics.EQUIPPED.isEmpty()) return;
        net.minecraft.entity.EntityPose pose = who.getPose();
        if (pose != net.minecraft.entity.EntityPose.STANDING && pose != net.minecraft.entity.EntityPose.CROUCHING) return;
        Vec3d feet = who.getLerpedPos(tickDelta);
        float body = net.minecraft.util.math.MathHelper.lerpAngleDegrees(tickDelta, who.prevBodyYaw, who.bodyYaw);
        float head = net.minecraft.util.math.MathHelper.lerpAngleDegrees(tickDelta, who.prevHeadYaw, who.headYaw);
        float headYaw = (float) Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(head - body));
        float pitch = (float) Math.toRadians(who.getPitch(tickDelta));
        double a = Math.toRadians(body);
        Vec3d forward = new Vec3d(-Math.sin(a), 0, Math.cos(a));
        Vec3d right = new Vec3d(-Math.cos(a), 0, -Math.sin(a));
        double unit = 0.9375 / 16.0;
        float time = System.currentTimeMillis() % 100000 / 1000f;
        Cosmetics.Sink sink = (corners, color) -> {
            for (float[] c : corners) {
                vertex(feet.add(right.x * c[0] * unit + forward.x * c[2] * unit, c[1] * unit,
                        right.z * c[0] * unit + forward.z * c[2] * unit), color);
            }
        };
        fade = 1f;
        for (String id : Cosmetics.EQUIPPED) {
            Cosmetics.Item item = Cosmetics.byId(id);
            if (item == null || firstPerson && item.slot != Cosmetics.Slot.AROUND) continue;
            Cosmetics.build(item, time, headYaw, pitch, who.isInSneakingPose() ? 3f : 0f, sink);
        }
    }

    private static void begin(VertexConsumer target, Matrix4f transform, Vec3d right) {
        buffer = target;
        matrix = transform;
        cam = Vec3d.ZERO;
        camRight = right;
        camUp = new Vec3d(0, 1, 0);
        fade = 1f;
    }

    /** Мастерская: то, что остаётся на полу и в воздухе вокруг. */
    public static void previewGround(VertexConsumer target, Matrix4f transform, Vec3d right) {
        begin(target, transform, right);
        long now = System.currentTimeMillis();
        Vec3d feet = Vec3d.ZERO;
        // шлейф тянется за спину, будто персонаж бежит
        TRAIL.clear();
        for (int i = 16; i >= 0; i--) TRAIL.add(new Point(new Vec3d(0, 0, -i * 0.12), now - i * 35L));
        trail(feet, now, false);
        rings(now);
        area = 6;
        ambient(feet, now);
        sakura(feet, now);
        area = 20;
        fade = 1f;
    }

    /** Мастерская: украшения на своём персонаже. */
    public static void previewSelf(VertexConsumer target, Matrix4f transform, Vec3d right) {
        begin(target, transform, right);
        long now = System.currentTimeMillis();
        Vec3d feet = Vec3d.ZERO;
        orbit(feet, now);
        aura(feet, now);
        helix(feet, now);
        gyro(feet, now);
        head(feet, 1.8);
        starsRing(feet, 1.8, now);
        wings(feet, 0f, now);
        fade = 1f;
    }

    /** Мастерская: эффекты на противнике. */
    public static void previewEnemy(VertexConsumer target, Matrix4f transform, Vec3d right, boolean alive) {
        begin(target, transform, right);
        long now = System.currentTimeMillis();
        sparks(now);
        beams(now);
        bolts(now);
        if (alive && Module.TARGET_RING.enabled) targetRing(Vec3d.ZERO, 0.6, 1.8, now);
        fade = 1f;
    }

    private static void vertex(Vec3d p, int color) {
        int a = (int) ((color >>> 24) * fade);
        buffer.vertex(matrix, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z))
                .color((a << 24) | (color & 0xFFFFFF));
    }

    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int ca, int cb, int cc, int cd) {
        vertex(a, ca);
        vertex(b, cb);
        vertex(c, cc);
        vertex(d, cd);
    }

    private static Vec3d around(Vec3d center, double radius, double angle) {
        return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    /** Плоское светящееся кольцо: прозрачное внутри, яркое по краю. */
    private static void ring(Vec3d center, double radius, double width, int color, float alpha) {
        int edge = Config.alpha(color, alpha);
        int clear = Config.alpha(color, 0f);
        double inner = Math.max(0, radius - width);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            double b = Math.PI * 2 * (i + 1) / 48;
            quad(around(center, inner, a), around(center, radius, a), around(center, radius, b),
                    around(center, inner, b), clear, edge, edge, clear);
            quad(around(center, radius, a), around(center, radius + 0.04, a), around(center, radius + 0.04, b),
                    around(center, radius, b), edge, edge, edge, edge);
        }
    }

    private static void diamond(Vec3d p, double size, int color) {
        Vec3d r = camRight.multiply(size);
        Vec3d u = camUp.multiply(size * 1.6);
        quad(p.add(u), p.add(r), p.subtract(u), p.subtract(r), color, color, color, color);
    }

    private static void glow(Vec3d p, double size, int color, float alpha) {
        disc(p, 0, size, Config.alpha(color, alpha), Config.alpha(color, alpha * 0.75f));
        disc(p, size, size * 2.4, Config.alpha(color, alpha * 0.3f), Config.alpha(color, 0f));
    }

    /** Круг или кольцо, всегда повёрнутые к камере. */
    private static void disc(Vec3d p, double inner, double outer, int in, int out) {
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            double b = Math.PI * 2 * (i + 1) / 12;
            quad(at(p, inner, a), at(p, outer, a), at(p, outer, b), at(p, inner, b), in, out, out, in);
        }
    }

    private static Vec3d at(Vec3d p, double radius, double angle) {
        return p.add(camRight.multiply(Math.cos(angle) * radius)).add(camUp.multiply(Math.sin(angle) * radius));
    }

    private static final int CRYSTAL = 0, ORB = 1, STAR = 2, HEART = 3, BUBBLE = 4;

    private static void shape(int kind, Vec3d p, double size, int color, float alpha) {
        int solid = Config.alpha(color, alpha);
        if (kind == CRYSTAL) {
            diamond(p, size, solid);
        } else if (kind == STAR) {
            int clear = Config.alpha(color, alpha * 0.15f);
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i;
                quad(p, at(p, size * 0.45, a - Math.PI / 4), at(p, size * 2.2, a),
                        at(p, size * 0.45, a + Math.PI / 4), solid, solid, clear, solid);
            }
        } else if (kind == HEART) {
            Vec3d previous = heart(p, size, 0);
            for (int i = 1; i <= 20; i++) {
                Vec3d next = heart(p, size, Math.PI * 2 * i / 20);
                quad(p, previous, next, p, solid, solid, solid, solid);
                previous = next;
            }
        } else if (kind == BUBBLE) {
            disc(p, size, size * 1.35, solid, solid);
            disc(p, 0, size, Config.alpha(color, 0f), Config.alpha(color, alpha * 0.25f));
        } else {
            glow(p, size * 0.8, color, alpha);
        }
    }

    private static Vec3d heart(Vec3d p, double size, double t) {
        double s = Math.sin(t);
        double x = s * s * s;
        double y = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16.0;
        return p.add(camRight.multiply(x * size * 1.7)).add(camUp.multiply(y * size * 1.7));
    }

    /** Цвет эффекта; со вторым цветом переливается по part (0..1 по кругу). */
    private static int tint(Module m, double part) {
        int first = Config.of(m);
        if (m.color2 < 0) return first;
        float t = (float) (0.5 - 0.5 * Math.cos(part * Math.PI * 2));
        return Anim.mix(first, 0xFF000000 | m.color2, t);
    }

    private static void trail(Vec3d feet, long now, boolean firstPerson) {
        Module m = Module.TRAIL;
        long life = (long) (700 * m.amount / m.speed);
        if (!m.enabled) {
            TRAIL.clear();
            return;
        }
        Point last = TRAIL.peekLast();
        if (last != null && last.pos().squaredDistanceTo(feet) > 25) TRAIL.clear();
        if (last == null || last.pos().squaredDistanceTo(feet) > 0.002) TRAIL.add(new Point(feet, now));
        while (!TRAIL.isEmpty() && now - TRAIL.peekFirst().time() > life) TRAIL.removeFirst();

        fade = m.alpha;
        int color = Config.of(m);
        Point previous = null;
        for (Point point : TRAIL) {
            if (previous != null && !(firstPerson && point.pos().squaredDistanceTo(feet) < 1.0)) {
                float age = (now - point.time()) / (float) life;
                int own = tint(m, age * 0.5);
                int a = Config.alpha(own, 0.6f * (1f - (now - previous.time()) / (float) life));
                int b = Config.alpha(own, 0.6f * (1f - age));
                Vec3d p = previous.pos().add(0, m.lift, 0);
                Vec3d q = point.pos().add(0, m.lift, 0);
                if (m.option >= 3) {
                    double wave = Math.sin(point.time() / 90.0) * 0.25;
                    shape(m.option == 3 ? ORB : HEART, q.add(0, 0.7 + wave, 0), 0.05 * m.size, own,
                            Math.max(0f, 1f - age));
                } else if (m.option == 0) {
                    double top = 0.15 + 1.1 * m.size;
                    quad(p.add(0, 0.15, 0), q.add(0, 0.15, 0), q.add(0, top, 0), p.add(0, top, 0), a, b, b, a);
                } else if (m.option == 1) {
                    double t = 0.07 * m.size;
                    for (double y : new double[]{0.3, 1.3}) {
                        quad(p.add(0, y, 0), q.add(0, y, 0), q.add(0, y + t, 0), p.add(0, y + t, 0), a, b, b, a);
                    }
                } else {
                    Vec3d side = new Vec3d(-(q.z - p.z), 0, q.x - p.x).normalize().multiply(0.3 * m.size);
                    Vec3d up = new Vec3d(0, 0.04, 0);
                    quad(p.add(side).add(up), q.add(side).add(up), q.subtract(side).add(up),
                            p.subtract(side).add(up), a, b, b, a);
                }
            }
            previous = point;
        }
    }

    private static void rings(long now) {
        Module m = Module.JUMP_CIRCLE;
        long life = (long) (800 / m.speed);
        RINGS.removeIf(p -> now - p.time() > life);
        fade = m.alpha;
        for (Point p : RINGS) {
            float t = (now - p.time()) / (float) life;
            double radius = 1.6 * m.size * Anim.easeOut(t);
            Vec3d center = p.pos().add(0, m.lift, 0);
            int color = tint(m, t * 0.5);
            if (m.option == 3) {
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI * 2 * i / 16;
                    int bright = Config.alpha(tint(m, i / 16.0), 0.9f * (1f - t));
                    int clear = Config.alpha(color, 0f);
                    quad(around(center, radius * 0.45, a - 0.03), around(center, radius * 1.25, a),
                            around(center, radius * 1.25, a), around(center, radius * 0.45, a + 0.03),
                            clear, bright, bright, clear);
                }
            } else if (m.option == 4) {
                ring(center, radius, radius, color, 0.7f * (1f - t));
            } else {
                ring(center, radius, 0.5 * m.size, color, 0.9f * (1f - t));
                if (m.option >= 1) ring(center, radius * 0.66, 0.3 * m.size, tint(m, 0.5), 0.7f * (1f - t));
                if (m.option == 2) ring(center, radius * 0.33, 0.2 * m.size, color, 0.6f * (1f - t));
            }
        }
    }

    private static void sparks(long now) {
        Module m = Module.HIT_PARTICLES;
        long life = (long) (600 / m.speed);
        int color = Config.of(m);
        SPARKS.removeIf(s -> now - s.time() > life);
        fade = m.alpha;
        for (Spark s : SPARKS) {
            float t = (now - s.time()) / (float) life;
            Vec3d pos = s.pos().add(s.velocity().multiply(Anim.easeOut(t)));
            if (m.option == 1) {
                Vec3d tail = pos.subtract(s.velocity().multiply(0.18 * (1f - t)));
                Vec3d w = camUp.multiply(0.02 * m.size);
                int head = Config.alpha(color, 1f - t);
                int end = Config.alpha(color, 0f);
                quad(pos.add(w), pos.subtract(w), tail.subtract(w), tail.add(w), head, head, end, end);
            } else {
                int kind = m.option == 3 ? STAR : m.option == 4 ? HEART : CRYSTAL;
                int own = tint(m, (Math.abs(s.velocity().x) * 0.7) % 1.0);
                shape(kind, pos.add(0, m.lift, 0), 0.06 * m.size * (1f - t * 0.5f), own, 1f - t);
            }
        }
        HITS.removeIf(p -> now - p.time() > life);
        for (Point p : HITS) {
            float t = (now - p.time()) / (float) life;
            ring(p.pos(), 1.3 * m.size * Anim.easeOut(t), 0.35, color, 1f - t);
        }
    }

    private static void beams(long now) {
        Module m = Module.KILL_EFFECT;
        long life = (long) (1400 / m.speed);
        BEAMS.removeIf(p -> now - p.time() > life);
        fade = m.alpha;
        for (Point p : BEAMS) {
            float t = (now - p.time()) / (float) life;
            killEffect(m, p.pos().add(0, m.lift, 0), t, p.time());
        }
    }

    /** t идёт от 0 до 1 за время жизни эффекта; seed делает разлёт частиц постоянным. */
    private static void killEffect(Module m, Vec3d at, float t, long seed) {
        java.util.Random random = new java.util.Random(seed);
        float left = 1f - t;
        Vec3d middle = at.add(0, 1, 0);
        int count = (int) (Math.max(0.3f, m.amount) * 30);
        switch (m.option) {
            case 1 -> { // взрыв осколков
                for (int i = 0; i < count * 2; i++) {
                    Vec3d way = new Vec3d(random.nextDouble() - 0.5, random.nextDouble() - 0.5,
                            random.nextDouble() - 0.5).normalize().multiply(1.5 + random.nextDouble() * 1.5);
                    Vec3d pos = middle.add(way.multiply(Anim.easeOut(t))).add(0, -1.2 * t * t, 0);
                    shape(CRYSTAL, pos, 0.07 * m.size * (1 - t * 0.5), tint(m, random.nextDouble()), left);
                }
                ring(middle, 2.2 * m.size * Anim.easeOut(t * 2), 0.3, tint(m, t), left);
            }
            case 2 -> { // души поднимаются вверх
                for (int ghost = 0; ghost < 5; ghost++) {
                    double start = random.nextDouble() * Math.PI * 2;
                    double speed = 1.8 + random.nextDouble() * 1.4;
                    for (int i = 0; i < 9; i++) {
                        double back = Math.max(0, t - i * 0.03);
                        double a = start + back * 6;
                        Vec3d pos = around(at.add(0, 0.4 + back * speed, 0), 0.35 + back * 0.5, a);
                        glow(pos, 0.07 * m.size * (1 - i / 11.0), tint(m, ghost / 5.0), left * (1 - i / 9f));
                    }
                }
            }
            case 3 -> { // салют: ракета и три разноцветных разрыва
                if (t < 0.3f) {
                    Vec3d head = at.add(0, 1 + 2.5 * t / 0.3, 0);
                    for (int i = 0; i < 6; i++) {
                        glow(head.add(0, -i * 0.18, 0), 0.06 * m.size * (1 - i / 7.0), tint(m, 0), 1f - i / 6f);
                    }
                } else {
                    float part = (t - 0.3f) / 0.7f;
                    for (int burst = 0; burst < 3; burst++) {
                        Vec3d center = at.add((burst - 1) * 0.9, 3.5 + (burst % 2) * 0.6, 0);
                        int color = m.color2 >= 0 ? tint(m, burst / 2.0)
                                : burst == 0 ? Config.of(m) : Config.PALETTE[(burst * 2) % Config.PALETTE.length];
                        for (int i = 0; i < count; i++) {
                            double a = Math.PI * 2 * random.nextDouble();
                            double y = random.nextDouble() * 2 - 1;
                            double flat = Math.sqrt(1 - y * y);
                            Vec3d way = new Vec3d(Math.cos(a) * flat, y, Math.sin(a) * flat);
                            Vec3d pos = center.add(way.multiply(1.4 * m.size * Anim.easeOut(part)))
                                    .add(0, -0.8 * part * part, 0);
                            shape(STAR, pos, 0.03 * m.size, color, 1f - part);
                        }
                    }
                }
            }
            case 4 -> { // сердца
                for (int i = 0; i < count / 2; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double radius = random.nextDouble() * 0.9;
                    double speed = 1 + random.nextDouble() * 1.8;
                    Vec3d pos = around(at.add(0, 0.3 + t * speed, 0), radius, a + t);
                    shape(HEART, pos, 0.09 * m.size, tint(m, random.nextDouble()), left);
                }
            }
            case 5 -> { // воронка: всё закручивается и втягивается в точку
                for (int i = 0; i < count * 3; i++) {
                    double start = random.nextDouble() * Math.PI * 2;
                    double radius = (0.4 + random.nextDouble() * 1.6) * m.size * left;
                    double height = random.nextDouble() * 2;
                    double a = start + t * t * 14;
                    Vec3d pos = around(at.add(0, 1 + (height - 1) * left, 0), radius, a);
                    glow(pos, 0.035 * m.size, tint(m, i / (double) (count * 3)), Math.min(1f, left * 3));
                }
                if (t > 0.75f) {
                    float flash = (t - 0.75f) / 0.25f;
                    glow(middle, 0.5 * m.size * flash, tint(m, 0.5), 1f - flash);
                }
            }
            case 6 -> { // расходящиеся волны по земле и вверх
                for (int i = 0; i < 4; i++) {
                    float part = t * 1.6f - i * 0.2f;
                    if (part <= 0 || part >= 1) continue;
                    ring(at.add(0, 0.05 + i * 0.5, 0), 3.0 * m.size * Anim.easeOut(part), 0.5,
                            tint(m, i / 4.0), 1f - part);
                }
            }
            case 7 -> { // светящийся крест над местом гибели
                double rise = Anim.easeOut(t * 3);
                int color = Config.alpha(tint(m, t), Math.min(1f, left * 2));
                Vec3d base = at.add(0, 0.6 + t * 0.8, 0);
                Vec3d wide = camRight.multiply(0.09 * m.size);
                Vec3d top = base.add(0, 1.8 * rise * m.size, 0);
                quad(base.subtract(wide), base.add(wide), top.add(wide), top.subtract(wide),
                        color, color, color, color);
                Vec3d bar = base.add(0, 1.25 * rise * m.size, 0);
                Vec3d arm = camRight.multiply(0.55 * m.size * rise);
                Vec3d thick = new Vec3d(0, 0.09 * m.size, 0);
                quad(bar.subtract(arm).subtract(thick), bar.add(arm).subtract(thick), bar.add(arm).add(thick),
                        bar.subtract(arm).add(thick), color, color, color, color);
                glow(bar, 0.25 * m.size, tint(m, t), left * 0.7f);
                ring(at.add(0, 0.05, 0), 1.4 * m.size * rise, 0.4, tint(m, t), left);
            }
            default -> { // луч
                int bottom = Config.alpha(tint(m, t), 0.8f * left);
                int top = Config.alpha(tint(m, t + 0.5), 0f);
                double radius = 0.45 * m.size * (1f - t * 0.6f);
                Vec3d up = new Vec3d(0, 6 * Anim.easeOut(t * 3), 0);
                for (int i = 0; i < 16; i++) {
                    Vec3d a = around(at, radius, Math.PI * 2 * i / 16);
                    Vec3d b = around(at, radius, Math.PI * 2 * (i + 1) / 16);
                    quad(a, b, b.add(up), a.add(up), bottom, bottom, top, top);
                }
                ring(at.add(0, 0.05, 0), 2.0 * m.size * Anim.easeOut(t), 0.5, tint(m, t), left);
            }
        }
    }

    /** Лепестки падают вокруг, покачиваясь и переворачиваясь. */
    private static void sakura(Vec3d feet, long now) {
        Module m = Module.SAKURA;
        if (!m.enabled) return;
        fade = m.alpha;
        int count = (int) ((area < 10 ? 24 : 70) * m.amount);
        double time = now / 1000.0 % 100000 * m.speed;
        for (int i = 0; i < count; i++) {
            // лепестки привязаны к сетке мира, а не к игроку, поэтому не тянутся за ним
            double x = feet.x + wrap(i * 7.31 + Math.sin(time * 0.6 + i) * 0.8 - feet.x, area);
            double z = feet.z + wrap(i * 11.87 + Math.cos(time * 0.5 + i) * 0.8 - feet.z, area);
            double y = feet.y + 6 - (time * (0.5 + i % 4 * 0.12) + i * 0.77) % 7;
            double turn = time * 2 + i;
            Vec3d p = new Vec3d(x, y, z);
            double s = 0.07 * m.size;
            Vec3d a = new Vec3d(Math.cos(turn) * s, Math.sin(turn * 1.3) * s * 0.6, Math.sin(turn) * s);
            Vec3d b = new Vec3d(-Math.sin(turn) * s * 0.6, Math.cos(turn) * s * 0.3, Math.cos(turn) * s * 0.6);
            int color = i % 3 == 0 ? 0xF2FFD1E3 : 0xF2FF9EC4;
            quad(p.add(a), p.add(b), p.subtract(a), p.subtract(b), color, color, color, color);
        }
    }

    private static double wrap(double value, double size) {
        return ((value % size) + size) % size - size / 2;
    }

    private static void starsRing(Vec3d feet, double height, long now) {
        Module m = Module.STARS_RING;
        if (!m.enabled) return;
        fade = m.alpha;
        for (int i = 0; i < 7; i++) {
            double a = now / 900.0 * m.speed + i * Math.PI * 2 / 7;
            Vec3d p = around(feet.add(0, height + 0.35 + Math.sin(a * 2) * 0.04 + m.lift, 0), 0.55 * m.size, a);
            int kind = m.option == 1 ? STAR : m.option == 2 ? CRYSTAL : m.option == 3 ? HEART : ORB;
            shape(kind, p, 0.045 * m.size, tint(m, i / 7.0), 0.9f);
        }
    }

    private static void ambient(Vec3d feet, long now) {
        Module m = Module.AMBIENT;
        if (!m.enabled) {
            FLIES.clear();
            return;
        }
        fade = m.alpha;
        boolean small = area < 10;
        double high = small ? 3 : 7;
        int wanted = (int) ((small ? 18 : 60) * m.amount);
        while (FLIES.size() > wanted) FLIES.remove(FLIES.size() - 1);
        while (FLIES.size() < wanted) {
            FLIES.add(feet.add((Math.random() - 0.5) * area, Math.random() * high, (Math.random() - 0.5) * area));
        }
        for (int i = 0; i < FLIES.size(); i++) {
            Vec3d base = FLIES.get(i);
            if (Math.abs(base.x - feet.x) > area / 2 || Math.abs(base.z - feet.z) > area / 2
                    || Math.abs(base.y - feet.y) > high * 2) {
                base = feet.add((Math.random() - 0.5) * area, Math.random() * high, (Math.random() - 0.5) * area);
                FLIES.set(i, base);
            }
            double time = now / 1000.0 % 100000 * m.speed + i * 1.7;
            double x = Math.sin(time * 0.6) * 0.35;
            double z = Math.cos(time * 0.45) * 0.35;
            double y;
            float alpha;
            if (m.option == 0 || m.option == 2) {
                // висят на месте и плавно разгораются и гаснут
                y = Math.sin(time * 0.7) * 0.3;
                alpha = 0.55f + 0.35f * (float) Math.sin(time * 0.9);
            } else {
                // снег падает, пузыри и пепел поднимаются; у краёв пути плавно исчезают
                double part = (time * (m.option == 1 ? 0.14 : 0.1) + i * 0.137) % 1.0;
                y = (m.option == 1 ? 1 - part : part) * high - base.y + feet.y;
                alpha = (float) Math.min(1, Math.sin(part * Math.PI) * 2.5);
            }
            Vec3d pos = base.add(x, y, z).add(0, m.lift, 0);
            int color = tint(m, i * 0.13);
            switch (m.option) {
                case 1 -> disc(pos, 0, 0.035 * m.size, Config.alpha(color, alpha), Config.alpha(color, alpha * 0.4f));
                case 2 -> shape(STAR, pos, 0.035 * m.size, color, alpha);
                case 3 -> shape(BUBBLE, pos, 0.06 * m.size, color, alpha * 0.8f);
                case 4 -> glow(pos, 0.018 * m.size, color, alpha);
                default -> glow(pos, 0.03 * m.size, color, alpha);
            }
        }
    }

    private static void head(Vec3d feet, double height) {
        if (Module.HALO.enabled) {
            Module m = Module.HALO;
            fade = m.alpha;
            long now = System.currentTimeMillis();
            Vec3d center = feet.add(0, height + 0.35 + m.lift, 0);
            double radius = 0.35 * m.size;
            if (m.option == 2) {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24 + now % 100000 / 2000.0 * m.speed;
                    double b = a + Math.PI * 2 / 24;
                    double peak = i % 3 == 1 ? 0.2 : 0.07;
                    int color = Config.alpha(tint(m, i / 24.0), 0.9f);
                    quad(around(center, radius, a), around(center, radius, b),
                            around(center.add(0, i % 3 == 0 ? peak : 0.07, 0), radius, b),
                            around(center.add(0, peak, 0), radius, a), color, color, color, color);
                }
            } else if (m.option == 3) {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12 + now % 100000 / 700.0 * m.speed;
                    shape(STAR, around(center.add(0, Math.sin(a * 3) * 0.04, 0), radius, a), 0.025 * m.size,
                            tint(m, i / 12.0), 0.95f);
                }
            } else {
                ring(center, radius, 0.12, tint(m, now % 4000 / 4000.0), 0.9f);
                if (m.option == 1) ring(center.add(0, 0.14, 0), radius * 0.65, 0.08, tint(m, 0.5), 0.8f);
            }
        }
        if (Module.CHINA_HAT.enabled) {
            Module m = Module.CHINA_HAT;
            fade = m.alpha;
            double tall = m.option == 1 ? 0.14 : m.option == 2 ? 0.65 : 0.32;
            double radius = (m.option == 1 ? 0.75 : 0.6) * m.size;
            Vec3d rim = feet.add(0, height - 0.02 + m.lift, 0);
            Vec3d tip = rim.add(0, tall + 0.02, 0);
            if (m.option == 3) {
                for (int i = 0; i < 5; i++) {
                    double part = i / 5.0;
                    ring(rim.add(0, part * 0.4, 0), radius * (1 - part * 0.85), 0.05, tint(m, part), 0.9f);
                }
            } else {
                for (int i = 0; i < 40; i++) {
                    Vec3d a = around(rim, radius, Math.PI * 2 * i / 40);
                    Vec3d b = around(rim, radius, Math.PI * 2 * (i + 1) / 40);
                    int center = Config.alpha(Config.of(m), 0.9f);
                    int edge = Config.alpha(tint(m, i / 40.0), m.color2 < 0 ? 0.35f : 0.7f);
                    quad(tip, a, b, tip, center, edge, edge, center);
                }
            }
        }
    }

    /** Полупрозрачные крылья из перьев, плавно машут за спиной. */
    private static void wings(Vec3d feet, float bodyYaw, long now) {
        Module m = Module.WINGS;
        if (!m.enabled) return;
        fade = m.alpha;
        double angle = Math.toRadians(bodyYaw);
        Vec3d forward = new Vec3d(-Math.sin(angle), 0, Math.cos(angle));
        Vec3d right = new Vec3d(-Math.cos(angle), 0, -Math.sin(angle));
        double flap = 0.55 + 0.35 * Math.sin(now / 1000.0 * 2.5 * m.speed);
        int inner = Config.alpha(Config.of(m), 0.8f);
        int outer = Config.alpha(tint(m, 0.5), m.color2 < 0 ? 0.1f : 0.55f);
        for (int side : new int[]{-1, 1}) {
            Vec3d root = feet.add(forward.multiply(-0.18)).add(right.multiply(side * 0.08))
                    .add(0, 1.25 + m.lift, 0);
            Vec3d out = right.multiply(side * Math.cos(flap)).add(forward.multiply(-Math.sin(flap)));
            if (m.option == 1) {
                // перепончатые крылья с острыми краями
                Vec3d elbow = feather(root, out, 50, 0.75 * m.size);
                Vec3d[] tips = {feather(root, out, 22, 1.45 * m.size), feather(root, out, -8, 1.15 * m.size),
                        feather(root, out, -38, 0.95 * m.size), feather(root, out, -70, 0.6 * m.size)};
                Vec3d last = elbow;
                for (Vec3d tip : tips) {
                    Vec3d fold = root.add(last.add(tip).multiply(0.5).subtract(root).multiply(0.6));
                    quad(root, last, fold, root, inner, outer, inner, inner);
                    quad(root, fold, tip, root, inner, inner, outer, inner);
                    last = tip;
                }
            } else if (m.option == 2) {
                double[][] lobes = {{45, 1.2, 38}, {-35, 0.85, 30}};
                for (double[] lobe : lobes) {
                    Vec3d previous = feather(root, out, lobe[0] - lobe[2], 0.25 * m.size);
                    for (int i = 1; i <= 10; i++) {
                        double part = i / 10.0;
                        double length = (0.25 + (lobe[1] - 0.25) * Math.sin(part * Math.PI)) * m.size;
                        Vec3d next = feather(root, out, lobe[0] - lobe[2] + 2 * lobe[2] * part, length);
                        int edge = Config.alpha(tint(m, part), 0.35f);
                        quad(root, previous, next, root, inner, edge, edge, inner);
                        previous = next;
                    }
                }
            } else if (m.option == 3) {
                for (int i = 0; i < 6; i++) {
                    double degrees = 60 - i * 22;
                    Vec3d tip = feather(root, out, degrees, (1.35 - i * 0.1) * m.size);
                    int end = Config.alpha(tint(m, i / 6.0), 0f);
                    int bright = Config.alpha(tint(m, i / 6.0), 0.9f);
                    quad(root, feather(root, out, degrees + 4, 0.4), tip,
                            feather(root, out, degrees - 4, 0.4), bright, bright, end, bright);
                }
            } else {
                int count = Math.max(4, Math.min(12, (int) (7 * m.amount)));
                double step = 119.0 / count;
                for (int i = 0; i < count; i++) {
                    Vec3d a = feather(root, out, 55 - i * step, (1.25 - i * 0.77 / count) * m.size);
                    Vec3d b = feather(root, out, 55 - i * step - step * 0.76, (0.85 - i * 0.56 / count) * m.size);
                    int edge = Config.alpha(tint(m, i / (double) count), m.color2 < 0 ? 0.1f : 0.55f);
                    quad(root, a, b, root, inner, edge, edge, inner);
                }
            }
        }
    }

    private static Vec3d feather(Vec3d root, Vec3d out, double degrees, double length) {
        double r = Math.toRadians(degrees);
        return root.add(out.multiply(Math.cos(r) * length)).add(0, Math.sin(r) * length, 0);
    }

    /** Отпечатки по очереди левой и правой ноги, постепенно гаснут. */
    private static void footprints(ClientPlayerEntity player, Vec3d feet, long now) {
        Module m = Module.FOOTPRINTS;
        if (!m.enabled) {
            STEPS.clear();
            return;
        }
        long life = (long) (3000 * m.amount / m.speed);
        STEPS.removeIf(p -> now - p.time() > life);
        Point last = STEPS.isEmpty() ? null : STEPS.get(STEPS.size() - 1);
        if (player.isOnGround() && (last == null || last.pos().squaredDistanceTo(feet) > 0.5)) {
            STEPS.add(new Point(feet, now));
            left = !left;
            sides.put(now, left ? 0.14 : -0.14);
        }
        sides.keySet().removeIf(t -> now - t > life);
        fade = m.alpha;
        double angle = Math.toRadians(player.bodyYaw);
        Vec3d right = new Vec3d(-Math.cos(angle), 0, -Math.sin(angle));
        for (Point p : STEPS) {
            float t = (now - p.time()) / (float) life;
            Vec3d at = p.pos().add(right.multiply(sides.getOrDefault(p.time(), 0.0))).add(0, 0.02, 0);
            ring(at, 0.11 * m.size, 0.11 * m.size, Config.of(m), 0.9f * (1f - t));
        }
    }

    /** Ломаная молния над местом убийства, живёт полсекунды. */
    private static void bolts(long now) {
        Module m = Module.LIGHTNING;
        long life = (long) (500 / m.speed);
        BOLTS.removeIf(p -> now - p.time() > life);
        fade = m.alpha;
        for (Point p : BOLTS) {
            float t = (now - p.time()) / (float) life;
            // форма не меняется между кадрами, потому что зависит от времени удара
            java.util.Random random = new java.util.Random(p.time());
            int color = Config.alpha(Config.of(m), 1f - t);
            Vec3d side = camRight.multiply(0.05 * m.size);
            Vec3d from = p.pos();
            for (int i = 1; i <= 10; i++) {
                Vec3d to = p.pos().add((random.nextDouble() - 0.5) * 0.9, i * 0.8, (random.nextDouble() - 0.5) * 0.9);
                quad(from.subtract(side), from.add(side), to.add(side), to.subtract(side), color, color, color, color);
                from = to;
            }
        }
    }

    /** Две светящиеся нити, которые поднимаются по спирали. */
    private static void helix(Vec3d feet, long now) {
        Module m = Module.HELIX;
        if (!m.enabled) return;
        fade = m.alpha;
        double time = now / 1000.0 % 100000 * m.speed;
        int strands = m.option == 1 ? 3 : m.option == 2 ? 1 : 2;
        int dots = Math.max(8, (int) ((m.option == 3 ? 10 : 28) * m.amount));
        for (int strand = 0; strand < strands; strand++) {
            for (int i = 0; i < dots; i++) {
                double part = (i / (double) dots + time * 0.25) % 1.0;
                double angle = part * Math.PI * 4 + Math.PI * 2 * strand / strands + time;
                Vec3d p = around(feet.add(0, part * 2.0 + m.lift, 0), 0.65, angle);
                float alpha = (float) Math.sin(part * Math.PI);
                if (m.option == 3) shape(HEART, p, 0.04 * m.size, tint(m, part), alpha);
                else glow(p, 0.028 * m.size, tint(m, part), alpha);
            }
        }
    }

    /** Два наклонённых кольца крутятся вокруг пояса. */
    private static void gyro(Vec3d feet, long now) {
        Module m = Module.GYRO;
        if (!m.enabled) return;
        fade = m.alpha;
        Vec3d center = feet.add(0, 0.95 + m.lift, 0);
        double time = now / 1000.0 % 100000 * 1.6 * m.speed;
        double radius = 0.8 * m.size;
        int rings = m.option == 0 ? 2 : 3;
        for (int ring = 0; ring < rings; ring++) {
            double turn = m.option == 2 ? Math.PI * ring / 3
                    : time * (ring == 0 ? 1 : ring == 1 ? -1.3 : 0.7) + ring * 1.5;
            Vec3d u = new Vec3d(Math.cos(turn), 0, Math.sin(turn));
            Vec3d v = new Vec3d(-Math.sin(turn) * 0.7, 0.71 * (ring == 1 ? -1 : 1), Math.cos(turn) * 0.7);
            Vec3d thick = new Vec3d(0, m.option == 2 ? 0.012 : 0.03, 0);
            int color = Config.alpha(tint(m, ring / (double) rings), 0.85f);
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                double b = Math.PI * 2 * (i + 1) / 40;
                Vec3d p = center.add(u.multiply(Math.cos(a) * radius)).add(v.multiply(Math.sin(a) * radius));
                Vec3d q = center.add(u.multiply(Math.cos(b) * radius)).add(v.multiply(Math.sin(b) * radius));
                quad(p.add(thick), q.add(thick), q.subtract(thick), p.subtract(thick), color, color, color, color);
            }
            if (m.option == 2) {
                double a = time * 2 + ring * 2.1;
                glow(center.add(u.multiply(Math.cos(a) * radius)).add(v.multiply(Math.sin(a) * radius)),
                        0.04, tint(m, ring / 3.0), 1f);
            }
        }
    }

    /** Падающие звёзды высоко над головой. Под крышей их не видно. */
    private static void meteors(Vec3d feet, long now) {
        Module m = Module.METEORS;
        if (!m.enabled) return;
        fade = m.alpha;
        int count = Math.max(1, (int) (8 * m.amount));
        for (int i = 0; i < count; i++) {
            long period = 2500 + i * 317L;
            double time = now * m.speed + i * 911.0;
            double part = (time % period) / period;
            java.util.Random random = new java.util.Random((long) (time / period) * 31 + i);
            Vec3d start = feet.add(random.nextDouble() * 80 - 40, 45 + random.nextDouble() * 15,
                    random.nextDouble() * 80 - 40);
            Vec3d way = new Vec3d(18, -14, 8);
            Vec3d head = start.add(way.multiply(part));
            Vec3d tail = head.subtract(way.multiply(0.18));
            Vec3d side = camUp.multiply(0.12 * m.size);
            int bright = Config.alpha(Config.of(m), (float) Math.sin(part * Math.PI));
            int clear = Config.alpha(Config.of(m), 0f);
            quad(head.add(side), head.subtract(side), tail, tail, bright, bright, clear, clear);
        }
    }

    private static void orbit(Vec3d feet, long now) {
        Module m = Module.ORBIT;
        if (!m.enabled) return;
        fade = m.alpha;
        int count = Math.max(1, (int) (4 * m.amount));
        int kind = m.option == 1 ? ORB : m.option == 2 ? STAR : m.option == 3 ? HEART
                : m.option == 4 ? BUBBLE : CRYSTAL;
        for (int i = 0; i < count; i++) {
            double angle = now / 1000.0 % 100000 * 1.8 * m.speed + Math.PI * 2 * i / count;
            Vec3d p = around(feet.add(0, 0.9 + 0.25 * Math.sin(angle * 2) + m.lift, 0), 0.9, angle);
            shape(kind, p, 0.07 * m.size, tint(m, i / (double) count), 0.95f);
        }
    }

    /** Вращающиеся дуги на земле вокруг ног. */
    private static void aura(Vec3d feet, long now) {
        Module m = Module.AURA;
        if (!m.enabled) return;
        fade = m.alpha;
        Vec3d center = feet.add(0, 0.03 + m.lift, 0);
        double turn = now / 1000.0 % 100000 * 1.5 * m.speed;
        double radius = 0.75 * m.size;
        if (m.option == 1) {
            ring(center, radius + 0.15, 0.55 * m.size, tint(m, turn * 0.1), 0.85f);
        } else if (m.option == 2) {
            ring(center, radius, 0.2, tint(m, 0), 0.85f);
            ring(center, radius * 1.45, 0.2, tint(m, 0.5), 0.6f);
        } else if (m.option == 3) {
            ring(center, radius + 0.1, 0.08, tint(m, 0), 0.8f);
            for (int i = 0; i < 5; i++) {
                Vec3d a = around(center, radius, turn * 0.5 + Math.PI * 2 * i / 5);
                Vec3d b = around(center, radius, turn * 0.5 + Math.PI * 2 * (i + 2) / 5);
                Vec3d side = new Vec3d(-(b.z - a.z), 0, b.x - a.x).normalize().multiply(0.025);
                int color = Config.alpha(tint(m, i / 5.0), 0.9f);
                quad(a.add(side), b.add(side), b.subtract(side), a.subtract(side), color, color, color, color);
            }
        } else if (m.option == 4) {
            for (int i = 0; i < 3; i++) {
                double part = (turn * 0.35 + i / 3.0) % 1.0;
                ring(center, radius * (0.3 + 1.4 * part), 0.25, tint(m, part), 0.9f * (float) (1 - part));
            }
        } else {
            int arcs = Math.max(1, Math.min(6, (int) Math.round(3 * m.amount)));
            for (int arc = 0; arc < arcs; arc++) {
                double start = turn + Math.PI * 2 * arc / arcs;
                int bright = Config.alpha(tint(m, arc / (double) arcs), 0.85f);
                int clear = Config.alpha(tint(m, arc / (double) arcs), 0f);
                double step = 4.2 / arcs / 14;
                for (int i = 0; i < 14; i++) {
                    double a = start + i * step;
                    double b = a + step;
                    quad(around(center, radius, a), around(center, radius, b),
                            around(center, radius + 0.18, b), around(center, radius + 0.18, a),
                            bright, bright, clear, clear);
                }
            }
        }
    }

    /** Крестики на блоках, где темно и могут появиться мобы. Сквозь стены не видны. */
    private static void spawnSpots(MinecraftClient client, ClientPlayerEntity player) {
        Module m = Module.LIGHT_OVERLAY;
        fade = m.alpha;
        int color = Config.alpha(0xFF3030, 0.75f);
        BlockPos center = player.getBlockPos();
        int radius = Math.max(4, Math.min(16, (int) (9 * m.amount)));
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable below = new BlockPos.Mutable();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -3; y <= 2; y++) {
                    pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    below.set(pos.getX(), pos.getY() - 1, pos.getZ());
                    if (!client.world.getBlockState(pos).isAir()
                            || !client.world.getBlockState(below).isSideSolidFullSquare(client.world, below, Direction.UP)
                            || client.world.getLightLevel(LightType.BLOCK, pos) > 0) continue;
                    Vec3d p = new Vec3d(pos.getX(), pos.getY() + 0.02, pos.getZ());
                    double w = 0.04 * m.size;
                    quad(p.add(0.2, 0, 0.2), p.add(0.2 + w, 0, 0.2), p.add(0.8, 0, 0.8), p.add(0.8 - w, 0, 0.8),
                            color, color, color, color);
                    quad(p.add(0.8 - w, 0, 0.2), p.add(0.8, 0, 0.2), p.add(0.2 + w, 0, 0.8), p.add(0.2, 0, 0.8),
                            color, color, color, color);
                }
            }
        }
    }

    /** Уменьшенные настоящие блоки с обычными текстурами на местах, где их ещё нет. */
    private static void ghosts(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider consumers) {
        for (Schematics.Cell c : GHOSTS) {
            matrices.push();
            matrices.translate(c.x() - cam.x + 0.14, c.y() - cam.y + 0.14, c.z() - cam.z + 0.14);
            matrices.scale(0.72f, 0.72f, 0.72f);
            client.getBlockRenderManager().renderBlockAsEntity(c.state(), matrices, consumers,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
            matrices.pop();
        }
        if (!GHOSTS.isEmpty() && consumers instanceof VertexConsumerProvider.Immediate immediate) immediate.draw();
        GHOSTS.clear();
    }

    /** Голограмма схемы: недостающие блоки цветом блока, неправильные красным. */
    private static void schematic(MinecraftClient client) {
        Schematics.Schematic s = Schematics.inWorld();
        if (s == null) return;
        fade = 1f;
        int drawn = 0;
        for (Schematics.Cell c : s.cells()) {
            if (Schematics.layer >= 0 && c.y() != Schematics.layer) continue;
            BlockPos pos = Schematics.origin.add(c.x(), c.y(), c.z());
            Vec3d min = new Vec3d(pos.getX(), pos.getY(), pos.getZ());
            if (min.squaredDistanceTo(cam) > 48 * 48) continue;
            var there = client.world.getBlockState(pos);
            if (there.isOf(c.state().getBlock())) continue;
            boolean wrong = !there.isAir() && !there.isReplaceable();
            if (!wrong && c.state().getFluidState().isEmpty()) {
                if (GHOSTS.size() < 1500) GHOSTS.add(new Schematics.Cell(pos.getX(), pos.getY(), pos.getZ(), c.state()));
                continue;
            }
            int color = Config.alpha(wrong ? 0xFF3030 : Schematics.color(c.state()), wrong ? 0.5f : 0.35f);
            double in = wrong ? -0.005 : 0.18;
            cube(min.add(in, in, in), 1 - in * 2, color);
            if (++drawn >= 3000) break;
        }
    }

    private static void cube(Vec3d p, double size, int color) {
        Vec3d x = new Vec3d(size, 0, 0);
        Vec3d y = new Vec3d(0, size, 0);
        Vec3d z = new Vec3d(0, 0, size);
        Vec3d far = p.add(size, size, size);
        quad(p, p.add(x), p.add(x).add(z), p.add(z), color, color, color, color);
        quad(p, p.add(x), p.add(x).add(y), p.add(y), color, color, color, color);
        quad(p, p.add(z), p.add(z).add(y), p.add(y), color, color, color, color);
        quad(far, far.subtract(x), far.subtract(x).subtract(z), far.subtract(z), color, color, color, color);
        quad(far, far.subtract(x), far.subtract(x).subtract(y), far.subtract(y), color, color, color, color);
        quad(far, far.subtract(z), far.subtract(z).subtract(y), far.subtract(y), color, color, color, color);
    }

    private static void targetRing(Vec3d feet, double width, double height, long now) {
        Module m = Module.TARGET_RING;
        fade = m.alpha;
        double time = now / 1000.0 % 100000 * 2.5 * m.speed;
        double radius = width * 0.95 * m.size;
        if (m.option == 2) {
            for (int ghost = 0; ghost < 3; ghost++) {
                for (int i = 0; i < 14; i++) {
                    double a = time * 1.4 + Math.PI * 2 * ghost / 3 - i * 0.13;
                    double y = height / 2 + Math.sin(a * 1.5 + ghost * 2) * height * 0.35;
                    glow(around(feet.add(0, y + m.lift, 0), radius, a), 0.05 * m.size * (1 - i / 16.0),
                            tint(m, ghost / 3.0), 1f - i / 14f);
                }
            }
        } else if (m.option == 3) {
            for (int i = 0; i < 8; i++) {
                double a = time * 0.6 + Math.PI * 2 * i / 8;
                double y = height * (i % 2 == 0 ? 0.65 : 0.35) + Math.sin(time + i) * 0.1;
                shape(CRYSTAL, around(feet.add(0, y + m.lift, 0), radius * 1.15, a), 0.06 * m.size,
                        tint(m, i / 8.0), 0.9f);
            }
        } else {
            int count = m.option == 1 ? 2 : 1;
            for (int ring = 0; ring < count; ring++) {
                double phase = time + ring * Math.PI;
                Vec3d center = feet.add(0, (Math.sin(phase) + 1) / 2 * height + m.lift, 0);
                Vec3d tail = new Vec3d(0, -Math.cos(phase) * 0.35, 0);
                for (int i = 0; i < 48; i++) {
                    Vec3d a = around(center, radius, Math.PI * 2 * i / 48);
                    Vec3d b = around(center, radius, Math.PI * 2 * (i + 1) / 48);
                    int edge = Config.alpha(tint(m, i / 48.0), 0.85f);
                    int clear = Config.alpha(tint(m, i / 48.0), 0f);
                    quad(a, b, b.add(tail), a.add(tail), edge, edge, clear, clear);
                }
            }
        }
    }

    /** Зона предмета ФТ/ХВ, который сейчас в руке. */
    private static void helper(MinecraftClient client, ClientPlayerEntity player, float tickDelta) {
        Helpers.Active active = Helpers.current(player);
        if (active == null) return;
        Module m = active.module();
        fade = m.alpha;
        int color = Config.of(m);
        int size = active.size();
        Vec3d feet = player.getLerpedPos(tickDelta);
        BlockPos at = player.getBlockPos();
        switch (active.kind().shape()) {
            case CIRCLE -> zone(feet.add(0, 0.05, 0), size, color);
            case THROW -> {
                Vec3d spot = landing(client, player, tickDelta, color);
                if (spot != null) zone(spot.add(0, 0.05, 0), size, color);
            }
            case BOX -> {
                double x = at.getX() - (size - 1) / 2;
                double z = at.getZ() - (size - 1) / 2;
                double y = size > 10 ? at.getY() - size / 2 : at.getY() - 1;
                frame(new Vec3d(x, y, z), size, size, size, color);
                // у трапки HolyWorld есть ещё урон в радиусе 3 блоков
                if (active.kind().id().equals("hw.trap")) zone(feet.add(0, 0.05, 0), 3, color);
            }
            case WALL -> {
                double pitch = player.getPitch(tickDelta);
                int half = (size - 1) / 2;
                if (Math.abs(pitch) > 45) {
                    double y = pitch > 0 ? at.getY() - 1 : at.getY() + 3;
                    frame(new Vec3d(at.getX() - half, y, at.getZ() - half), size, 1, size, color);
                } else {
                    var facing = player.getHorizontalFacing();
                    BlockPos front = at.offset(facing, 3);
                    boolean alongX = facing.getAxis() == Direction.Axis.Z;
                    Vec3d corner = new Vec3d(front.getX() - (alongX ? half : 0), at.getY(),
                            front.getZ() - (alongX ? 0 : half));
                    frame(corner, alongX ? size : 1, size, alongX ? 1 : size, color);
                }
            }
        }
    }

    private static void zone(Vec3d center, double radius, int color) {
        ring(center, radius, Math.min(1.2, radius * 0.25), color, 0.8f);
        ring(center.add(0, 1.0, 0), radius, 0.02, color, 0.5f);
    }

    /** Рёбра прямоугольной коробки. */
    private static void frame(Vec3d c, double sx, double sy, double sz, int color) {
        int line = Config.alpha(color, 0.9f);
        double t = 0.04;
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                edge(c.add(0, a * sy, b * sz), c.add(sx, a * sy, b * sz), t, line);
                edge(c.add(a * sx, 0, b * sz), c.add(a * sx, sy, b * sz), t, line);
                edge(c.add(a * sx, b * sy, 0), c.add(a * sx, b * sy, sz), t, line);
            }
        }
    }

    /** Точка падения брошенного снежка вместе с линией полёта. */
    private static Vec3d landing(MinecraftClient client, ClientPlayerEntity player, float tickDelta, int color) {
        Vec3d pos = player.getCameraPosVec(tickDelta).subtract(0, 0.1, 0);
        Vec3d own = player.getVelocity();
        Vec3d velocity = player.getRotationVec(tickDelta).multiply(1.5)
                .add(own.x, player.isOnGround() ? 0 : own.y, own.z);
        int line = Config.alpha(color, 0.9f);
        for (int step = 0; step < 150; step++) {
            velocity = velocity.add(0, -0.03, 0).multiply(0.99);
            Vec3d next = pos.add(velocity);
            BlockHitResult hit = client.world.raycast(new RaycastContext(pos, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            boolean landed = hit.getType() == HitResult.Type.BLOCK;
            if (landed) next = hit.getPos();
            if (step > 0) {
                Vec3d side = camUp.multiply(0.025);
                quad(pos.add(side), next.add(side), next.subtract(side), pos.subtract(side), line, line, line, line);
            }
            pos = next;
            if (landed) return pos;
        }
        return null;
    }

    /** Куда упадёт перл, который игрок сам держит в руке. Чужие перлы не отслеживаются. */
    private static void pearl(MinecraftClient client, ClientPlayerEntity player, float tickDelta) {
        if (!player.getMainHandStack().isOf(Items.ENDER_PEARL) && !player.getOffHandStack().isOf(Items.ENDER_PEARL)) {
            return;
        }
        Module m = Module.PREDICT;
        fade = m.alpha;
        int color = Config.of(m);
        Vec3d pos = player.getCameraPosVec(tickDelta).subtract(0, 0.1, 0);
        Vec3d own = player.getVelocity();
        Vec3d velocity = player.getRotationVec(tickDelta).multiply(1.5)
                .add(own.x, player.isOnGround() ? 0 : own.y, own.z);
        double width = 0.025 * m.size;
        for (int step = 0; step < 150; step++) {
            velocity = velocity.add(0, -0.03, 0).multiply(0.99);
            Vec3d next = pos.add(velocity);
            BlockHitResult hit = client.world.raycast(new RaycastContext(pos, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            boolean landed = hit.getType() == HitResult.Type.BLOCK;
            if (landed) next = hit.getPos();
            if (step > 0) {
                Vec3d side = camUp.multiply(width);
                int line = Config.alpha(color, 0.9f);
                quad(pos.add(side), next.add(side), next.subtract(side), pos.subtract(side), line, line, line, line);
            }
            pos = next;
            if (landed) {
                Vec3d spot = pos.add(0, 0.03, 0);
                ring(spot, 0.6 * m.size, 0.4, color, 0.9f);
                glow(spot.add(0, 0.2, 0), 0.1 * m.size, color, 0.9f);
                return;
            }
        }
    }

    /** Лучи над своими метками. */
    private static void marks() {
        Module m = Module.WAYPOINTS;
        fade = m.alpha;
        for (Waypoint point : Waypoint.here()) {
            Vec3d base = new Vec3d(point.x + 0.5, point.y, point.z + 0.5);
            if (base.squaredDistanceTo(cam) > 192 * 192) continue;
            int color = Config.PALETTE[Math.floorMod(point.color, Config.PALETTE.length)];
            int low = Config.alpha(color, 0.55f);
            int high = Config.alpha(color, 0f);
            Vec3d side = camRight.multiply(0.12 * m.size);
            Vec3d up = new Vec3d(0, 40, 0);
            quad(base.subtract(side), base.add(side), base.add(side).add(up), base.subtract(side).add(up),
                    low, low, high, high);
        }
    }

    private static void block(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        VoxelShape shape = client.world.getBlockState(pos).getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return;
        Box box = shape.getBoundingBox().offset(pos.getX(), pos.getY(), pos.getZ()).expand(0.003);
        Module m = Module.BLOCK_OVERLAY;
        fade = m.alpha;
        double time = System.currentTimeMillis() / 1000.0 * m.speed;
        Vec3d a = new Vec3d(box.minX, box.minY, box.minZ);
        Vec3d b = new Vec3d(box.maxX, box.minY, box.minZ);
        Vec3d c = new Vec3d(box.maxX, box.minY, box.maxZ);
        Vec3d d = new Vec3d(box.minX, box.minY, box.maxZ);
        double height = box.maxY - box.minY;
        Vec3d up = new Vec3d(0, height, 0);
        Vec3d[][] sides = {{a, b}, {b, c}, {c, d}, {d, a}};

        if (m.option != 7) {
            for (Vec3d[] side : sides) face(m, side[0], side[1], side[1].add(up), side[0].add(up), time);
            face(m, a, b, c, d, time);
            face(m, a.add(up), b.add(up), c.add(up), d.add(up), time);
        }
        if (m.option == 5) {
            // светящаяся полоса ездит вверх и вниз
            double level = (Math.sin(time * 2) + 1) / 2 * height;
            int bright = Config.alpha(Config.of(m), 0.9f);
            int clear = Config.alpha(Config.of(m), 0f);
            for (Vec3d[] side : sides) {
                Vec3d p = side[0].add(0, level, 0);
                Vec3d q = side[1].add(0, level, 0);
                double tail = Math.max(0, level - 0.25);
                quad(p, q, side[1].add(0, tail, 0), side[0].add(0, tail, 0), bright, bright, clear, clear);
            }
        }

        int line = Config.alpha(Config.of(m), 0.95f);
        double thick = 0.008 * m.size;
        for (Vec3d[] side : sides) {
            edge(side[0], side[1], thick, line);
            edge(side[0].add(up), side[1].add(up), thick, line);
            edge(side[0], side[0].add(up), thick, line);
        }
    }

    /** Ребро из двух тонких полосок крест-накрест, чтобы было видно с любой стороны. */
    private static void edge(Vec3d p, Vec3d q, double t, int color) {
        boolean vertical = Math.abs(p.y - q.y) > 0.0001;
        Vec3d first = vertical ? new Vec3d(t, 0, 0) : new Vec3d(0, t, 0);
        Vec3d second = vertical || Math.abs(p.x - q.x) > 0.0001 ? new Vec3d(0, 0, t) : new Vec3d(t, 0, 0);
        for (Vec3d w : new Vec3d[]{first, second}) {
            quad(p.add(w), q.add(w), q.subtract(w), p.subtract(w), color, color, color, color);
        }
    }

    /** Точка внутри грани: u и v от 0 до 1. */
    private static Vec3d on(Vec3d a, Vec3d b, Vec3d c, Vec3d d, double u, double v) {
        return mix(mix(a, b, u), mix(d, c, u), v);
    }

    private static Vec3d mix(Vec3d a, Vec3d b, double t) {
        return a.add(b.subtract(a).multiply(t));
    }

    private static void face(Module m, Vec3d a, Vec3d b, Vec3d c, Vec3d d, double time) {
        int base = Config.of(m);
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 4);
        int soft = Config.alpha(base, 0.3f);
        switch (m.option) {
            case 1 -> {
                int low = Config.alpha(base, 0.65f);
                int high = Config.alpha(base, 0.05f);
                quad(a, b, c, d, low, low, high, high);
            }
            case 2 -> {
                int color = Config.alpha(base, 0.08f + 0.45f * pulse);
                quad(a, b, c, d, color, color, color, color);
            }
            case 3, 10, 11, 12, 13, 14 -> {
                int n = 10;
                for (int i = 0; i < n; i++) {
                    for (int j = 0; j < n; j++) {
                        Vec3d p = on(a, b, c, d, i / (double) n, j / (double) n);
                        Vec3d q = on(a, b, c, d, (i + 1) / (double) n, j / (double) n);
                        Vec3d r = on(a, b, c, d, (i + 1) / (double) n, (j + 1) / (double) n);
                        Vec3d t = on(a, b, c, d, i / (double) n, (j + 1) / (double) n);
                        quad(p, q, r, t, surface(m, p, time), surface(m, q, time),
                                surface(m, r, time), surface(m, t, time));
                    }
                }
            }
            case 4 -> {
                for (int i = 0; i < 8; i++) {
                    float wave = 0.5f + 0.5f * (float) Math.sin(i * Math.PI / 2 - time * 6);
                    int color = Config.alpha(base, 0.05f + 0.5f * wave);
                    quad(on(a, b, c, d, 0, i / 8.0), on(a, b, c, d, 1, i / 8.0),
                            on(a, b, c, d, 1, (i + 1) / 8.0), on(a, b, c, d, 0, (i + 1) / 8.0),
                            color, color, color, color);
                }
            }
            case 5 -> {
                int faint = Config.alpha(base, 0.12f);
                quad(a, b, c, d, faint, faint, faint, faint);
            }
            case 6 -> {
                int shift = (int) (time * 3);
                for (int i = 0; i < 4; i++) {
                    for (int j = 0; j < 4; j++) {
                        int color = Config.alpha(base, (i + j + shift) % 2 == 0 ? 0.45f : 0.08f);
                        quad(on(a, b, c, d, i / 4.0, j / 4.0), on(a, b, c, d, (i + 1) / 4.0, j / 4.0),
                                on(a, b, c, d, (i + 1) / 4.0, (j + 1) / 4.0), on(a, b, c, d, i / 4.0, (j + 1) / 4.0),
                                color, color, color, color);
                    }
                }
            }
            case 8 -> {
                for (int i = 0; i < 8; i++) {
                    double flame = 0.55 + 0.4 * Math.sin(time * 7 + i * 1.9) * Math.sin(time * 3 + i);
                    int low = Config.alpha(base, 0.75f);
                    int high = Config.alpha(base, 0f);
                    quad(on(a, b, c, d, i / 8.0, 0), on(a, b, c, d, (i + 1) / 8.0, 0),
                            on(a, b, c, d, (i + 1) / 8.0, flame), on(a, b, c, d, i / 8.0, flame), low, low, high, high);
                }
            }
            case 9 -> quad(a, b, c, d, hue(time), hue(time + 1), hue(time + 2), hue(time + 3));
            default -> quad(a, b, c, d, soft, soft, soft, soft);
        }
    }

    /** Плавный цвет в точке: соседние грани стыкуются без швов. */
    private static int surface(Module m, Vec3d p, double time) {
        int base = Config.of(m);
        double wave = (Math.sin(p.x * 5 + time * 1.7) + Math.sin(p.y * 6 - time * 2.1)
                + Math.sin(p.z * 5 + time * 1.3) + Math.sin((p.x + p.y + p.z) * 3 + time)) / 4;
        float soft = (float) (wave * 0.5 + 0.5);
        return switch (m.option) {
            // вода: тонкие яркие прожилки света
            case 10 -> Anim.mix(0x662A7BD0, 0xD0D8F6FF, (float) Math.pow(1 - Math.abs(wave), 6));
            // лава: тёмная корка и раскалённые пятна
            case 11 -> soft < 0.5f ? Anim.mix(0xA0300500, 0xB0E0400A, soft * 2)
                    : Anim.mix(0xB0E0400A, 0xE0FFD84A, (soft - 0.5f) * 2);
            // космос: фиолетовые туманности и мерцающие звёзды
            case 12 -> {
                double star = Math.sin(p.x * 91.7 + p.y * 53.3) * Math.sin(p.z * 77.1 + p.y * 31.9 + time * 2);
                yield star > 0.82 ? 0xE0FFFFFF : Anim.mix(0xB0090620, 0xA07A35C8, soft);
            }
            // голограмма: бегущие строки развёртки
            case 13 -> Config.alpha(base, 0.08f + 0.5f * (float) Math.pow(Math.sin(p.y * 40 - time * 6) * 0.5 + 0.5, 4)
                    + 0.15f * soft);
            // кристалл: радужные блики поверх цвета функции
            case 14 -> Anim.mix(Config.alpha(base, 0.3f), hue(wave * 4 + time), (float) Math.pow(soft, 2));
            // перелив: цвет плавно переходит в белый блик
            default -> Anim.mix(Config.alpha(base, 0.28f), 0xB0FFFFFF, (float) Math.pow(soft, 4));
        };
    }

    private static int hue(double time) {
        return Config.alpha(java.awt.Color.HSBtoRGB((float) (time / 4 - Math.floor(time / 4)), 0.75f, 1f), 0.4f);
    }
}
