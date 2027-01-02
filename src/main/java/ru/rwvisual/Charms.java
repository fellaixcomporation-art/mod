package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Брелки на рукояти меча и инструментов. */
public final class Charms {
    public record Charm(String id, String name, String... rows) {}

    public static final Charm[] ALL = {
            new Charm("heart", "Сердечко",
                    ".RR.RR.", "RWRRRRR", "RRRRRRR", ".RRRRR.", "..RRR..", "...R..."),
            new Charm("star", "Звезда",
                    "...Y...", "..YYY..", "YYYWYYY", ".YYYYY.", ".YY.YY.", "YY...YY"),
            new Charm("skull", "Череп",
                    ".WWWWW.", "WWWWWWW", "WKKWKKW", "WKKWKKW", "WWWKWWW", ".WWWWW.", ".WKWKW."),
            new Charm("gem", "Алмаз",
                    "..CCC..", ".CWCCC.", "CWCCCCC", "CCCCCCC", ".CCCCC.", "..CCC..", "...C..."),
            new Charm("creeper", "Крипер",
                    "GGGGGGG", "GKKGKKG", "GKKGKKG", "GGGKGGG", "GGKKKGG", "GGKKKGG", "GGKGKGG"),
            new Charm("moon", "Полумесяц",
                    "..YYY..", ".YY....", "YY.....", "YY.....", "YY.....", ".YY..Y.", "..YYY.."),
            new Charm("apple", "Яблоко",
                    "...B.G.", "...BG..", ".YYYYY.", "YWYYYYY", "YYYYYYY", "YYYYYYY", ".YY.YY."),
            new Charm("crown", "Корона",
                    "Y..Y..Y", "YY.Y.YY", "YYYYYYY", "YRYCYRY", "YYYYYYY"),
            new Charm("ghost", "Призрак",
                    "..WWW..", ".WWWWW.", "WKWWKWW", "WKWWKWW", "WWWWWWW", "WWWWWWW", "W.W.W.W"),
            new Charm("clover", "Клевер",
                    ".GG.GG.", "GGGGGGG", ".GGGGG.", "..GBG..", ".GGGGG.", "GGGBGGG", ".GG.BG."),
            new Charm("flame", "Огонёк",
                    "...O...", "..OO...", "..OOO.O", ".OOYOOO", "OOYYYOO", "OYYWYYO", ".OYWYO."),
            new Charm("snow", "Снежинка",
                    "C..C..C", ".C.C.C.", "..CCC..", "CCCWCCC", "..CCC..", ".C.C.C.", "C..C..C"),
            new Charm("bell", "Колокольчик",
                    "...Y...", "..YYY..", ".YWYYY.", ".YWYYY.", ".YYYYY.", "YYYYYYY", "...B..."),
            new Charm("key", "Ключик",
                    "..YYY..", ".Y...Y.", ".Y...Y.", "..YYY..", "...Y...", "...YY..", "...Y...", "...YY.."),
            new Charm("cat", "Котик",
                    "O.....O", "OO...OO", "OOOOOOO", "OGOOOGO", "OOOPOOO", "OOWWWOO", ".OOOOO."),
            new Charm("totem", "Тотем",
                    "..YYY..", ".YGYGY.", ".YYYYY.", "YYYBYYY", "Y.YYY.Y", "..YYY..", "..Y.Y.."),
            new Charm("pearl", "Эндер-перл",
                    "..TTT..", ".TWTTT.", "TWTDDTT", "TTDKKDT", "TTDKKDT", ".TTDDT.", "..TTT.."),
            new Charm("mushroom", "Гриб",
                    "..RRR..", ".RWRRR.", "RRRRWRR", "RWRRRRR", "..WWW..", "..WKW..", "..WWW.."),
            new Charm("bolt", "Молния",
                    "...YYY.", "..YYY..", ".YYY...", "YYYYYY.", "..YYY..", ".YY....", "Y......"),
            new Charm("rainbow", "Радуга",
                    ".RRRRR.", "ROOOOOR", "ROYYYOR", "OYGGGYO", "YGCCCGY", "GC...CG", "WW...WW")
    };

    /** Пусто - брелка нет. */
    public static String selected = "";
    public static float size = 1f;

    public static Charm current() {
        for (Charm charm : ALL) if (charm.id().equals(selected)) return charm;
        return null;
    }

    private static int color(char c) {
        return switch (c) {
            case 'R' -> 0xE8344A;
            case 'W' -> 0xFFFFFF;
            case 'Y' -> 0xFFD23B;
            case 'K' -> 0x1B1B22;
            case 'C' -> 0x4FE3F0;
            case 'G' -> 0x4CC94C;
            case 'B' -> 0x8A5A2B;
            case 'O' -> 0xFF8A26;
            case 'P' -> 0xFF8FC8;
            case 'T' -> 0x1F9C86;
            case 'D' -> 0x0E5A50;
            default -> 0xFFFFFF;
        };
    }

    // ---------- значок в магазине ----------

    /** Цепочка и брелок сверху вниз от точки x, y. */
    public static void icon(DrawContext ctx, Charm charm, float x, float y, float pixel, float angle) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0f);
        ctx.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotation(angle));
        for (int i = 0; i < 3; i++) Ui.round(ctx, -pixel / 2, i * pixel, pixel, pixel * 0.7f, 0, 0xFFB9B9C6);
        String[] rows = charm.rows();
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                char c = rows[row].charAt(col);
                if (c == '.') continue;
                Ui.round(ctx, (col - rows[row].length() / 2f) * pixel, (row + 3) * pixel, pixel, pixel, 0,
                        0xFF000000 | color(c));
            }
        }
        ctx.getMatrices().pop();
    }

    // ---------- в руке ----------

    private static final class Swing {
        final Vector3f last = new Vector3f();
        float angle;
        float speed;
        long time;
    }

    private static final Swing[] SWINGS = {new Swing(), new Swing(), new Swing(), new Swing()};

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, LivingEntity entity,
                              ItemStack stack, boolean left, boolean firstPerson) {
        Charm charm = current();
        if (charm == null || entity == null || entity != MinecraftClient.getInstance().player
                || stack == null || !Glow.isTool(stack)) return;

        // те же сдвиг, поворот и размер, что игра даёт мечу в руке, чтобы попасть в рукоять
        float side = left ? -1f : 1f;
        float scale = firstPerson ? 0.68f : 0.85f;
        Matrix4f model = new Matrix4f(matrices.peek().getPositionMatrix());
        if (firstPerson) model.translate(side * 1.13f / 16f, 3.2f / 16f, 1.13f / 16f);
        else model.translate(0f, 4f / 16f, 0.5f / 16f);
        model.rotateXYZ(0f, (float) Math.toRadians(-90), (float) Math.toRadians(firstPerson ? 25 : 55));
        model.scale(scale).translate(-0.5f, -0.5f, -0.5f);

        Vector3f anchor = model.transformPosition(new Vector3f(0.17f, 0.17f, 0.5f));
        float unit = model.transformDirection(new Vector3f(1f, 0f, 0f)).length();
        // в инвентаре ось y смотрит вниз
        Vector3f down = new Vector3f(0f, unit > 3f ? 1f : -1f, 0f);
        Vector3f forward = unit > 3f ? new Vector3f(0f, 0f, -1f) : new Vector3f(anchor).normalize();
        Vector3f right = new Vector3f(down).cross(forward).normalize();
        if (unit > 3f) right.set(1f, 0f, 0f);

        // покачивание: пружинка, которую толкает движение руки
        Swing s = SWINGS[(firstPerson ? 0 : 2) + (left ? 1 : 0)];
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - s.time) / 1_000_000_000f);
        s.time = now;
        float push = new Vector3f(anchor).sub(s.last).dot(right) / Math.max(0.001f, unit);
        s.last.set(anchor);
        if (Math.abs(push) < 1f) s.speed -= push * 8f;
        s.speed += (-s.angle * 40f - s.speed * 3f) * dt;
        s.angle = Math.max(-1.2f, Math.min(1.2f, s.angle + s.speed * dt));
        float angle = s.angle + 0.08f * (float) Math.sin(now / 400_000_000.0);

        float pixel = unit * 0.032f * size;
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        Vector3f x = new Vector3f(right).mul(cos).sub(new Vector3f(down).mul(sin)).mul(pixel);
        Vector3f y = new Vector3f(down).mul(cos).add(new Vector3f(right).mul(sin)).mul(pixel);
        Vector3f z = new Vector3f(x).cross(y).normalize().mul(pixel);

        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getDebugQuads());
        for (int i = 0; i < 3; i++) {
            cube(buffer, anchor, x, y, z, -0.35f, i, 0.7f, i % 2 == 0 ? 0xC9C9D6 : 0x8E8E9E);
        }
        String[] rows = charm.rows();
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                char c = rows[row].charAt(col);
                if (c != '.') cube(buffer, anchor, x, y, z, col - rows[row].length() / 2f, row + 3, 1f, color(c));
            }
        }
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final float[] SHADE = {1f, 0.9f, 0.75f, 0.6f, 0.8f, 0.7f};

    private static void cube(VertexConsumer buffer, Vector3f anchor, Vector3f x, Vector3f y, Vector3f z,
                             float px, float py, float width, int rgb) {
        Vector3f[] points = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            float dx = px + ((i & 1) == 0 ? 0f : width);
            float dy = py + ((i & 2) == 0 ? 0f : 1f);
            float dz = (i & 4) == 0 ? -0.5f : 0.5f;
            points[i] = new Vector3f(anchor).add(x.x * dx, x.y * dx, x.z * dx)
                    .add(y.x * dy, y.y * dy, y.z * dy).add(z.x * dz, z.y * dz, z.z * dz);
        }
        for (int f = 0; f < 6; f++) {
            int r = (int) (((rgb >> 16) & 255) * SHADE[f]);
            int g = (int) (((rgb >> 8) & 255) * SHADE[f]);
            int b = (int) ((rgb & 255) * SHADE[f]);
            for (int index : FACES[f]) {
                Vector3f p = points[index];
                buffer.vertex(p.x, p.y, p.z).color(r, g, b, 255);
            }
        }
    }
}
