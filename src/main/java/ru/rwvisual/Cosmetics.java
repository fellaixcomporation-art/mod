package ru.rwvisual;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Косметика из маленьких кубиков. Координаты в пикселях модели игрока:
 * x вправо от игрока, y вверх от ступней, z вперёд. Голова: y 24..32, туловище: y 12..24.
 */
public final class Cosmetics {
    public enum Slot {
        HEAD("Голова"), FACE("Лицо"), BACK("Спина"), SHOULDER("Плечо"), AROUND("Вокруг");

        public final String title;

        Slot(String title) {
            this.title = title;
        }
    }

    private static final int STILL = 0;
    private static final int FLAP = 1;
    private static final int SPIN = 2;
    private static final int ORBIT = 3;
    private static final int BOB = 4;

    private record Cube(float x, float y, float z, float w, float h, float d, int color, int anim, float phase) {}

    public static final class Item {
        public final String id;
        public final String name;
        public final Slot slot;
        private final List<Cube> cubes = new ArrayList<>();
        private int anim;
        private float phase;

        private Item(String id, String name, Slot slot) {
            this.id = id;
            this.name = name;
            this.slot = slot;
        }

        private Item b(double x, double y, double z, double w, double h, double d, int rgb) {
            cubes.add(new Cube((float) x, (float) y, (float) z, (float) w, (float) h, (float) d,
                    0xFF000000 | rgb, anim, phase));
            return this;
        }

        /** Кубик и его зеркальная копия по другую сторону. */
        private Item m(double x, double y, double z, double w, double h, double d, int rgb) {
            return b(x, y, z, w, h, d, rgb).b(-x - w, y, z, w, h, d, rgb);
        }

        /** Круглый слой из узких полосок. */
        private Item disc(double cx, double y, double cz, double r, double h, int rgb) {
            double step = 0.7;
            int n = Math.max(1, (int) Math.round(r / step));
            double width = r / n;
            for (int i = -n; i < n; i++) {
                double mid = (i + 0.5) * width;
                double half = Math.round(Math.sqrt(Math.max(0, r * r - mid * mid)) / 0.35) * 0.35;
                if (half > 0) b(cx + i * width, y, cz - half, width, h, half * 2, rgb);
            }
            return this;
        }

        /** Конус или цилиндр из тонких круглых слоёв. */
        private Item cone(double y0, double y1, double r0, double r1, int rgb) {
            int n = Math.max(1, (int) Math.round(y1 - y0));
            double h = (y1 - y0) / n;
            for (int i = 0; i < n; i++) disc(0, y0 + i * h, 0, r0 + (r1 - r0) * i / n, h, rgb);
            return this;
        }

        /** Купол: половина шара. */
        private Item dome(double y, double r, double height, int rgb) {
            int n = Math.max(2, (int) Math.round(height / 0.7));
            for (int i = 0; i < n; i++) {
                double k = (i + 0.5) / n;
                disc(0, y + i * height / n, 0, r * Math.sqrt(1 - k * k * 0.92), height / n, rgb);
            }
            return this;
        }

        /** Изогнутый сужающийся отросток из маленьких кубиков: начало, изгиб, конец. */
        private Item curve(double[] a, double[] bend, double[] z, double s0, double s1, int rgb, boolean mirror) {
            int n = 18;
            for (int i = 0; i <= n; i++) {
                double t = i / (double) n;
                double u = 1 - t;
                double size = s0 + (s1 - s0) * t;
                double x = u * u * a[0] + 2 * u * t * bend[0] + t * t * z[0] - size / 2;
                double y = u * u * a[1] + 2 * u * t * bend[1] + t * t * z[1] - size / 2;
                double depth = u * u * a[2] + 2 * u * t * bend[2] + t * t * z[2] - size / 2;
                if (mirror) m(x, y, depth, size, size, size, rgb);
                else b(x, y, depth, size, size, size, rgb);
            }
            return this;
        }

        /** Кольцо из мелких кубиков. */
        private Item torus(double y, double r, double size, int rgb) {
            int n = (int) Math.round(Math.PI * 2 * r / (size * 0.75));
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                b(Math.cos(a) * r - size / 2, y, Math.sin(a) * r - size / 2, size, size, size, rgb);
            }
            return this;
        }

        private Item anim(int type, double start) {
            anim = type;
            phase = (float) start;
            return this;
        }
    }

    /** Куда отдавать грани: четыре угла (x, y, z) и цвет. */
    public interface Sink {
        void face(float[][] corners, int color);
    }

    public static final List<Item> ALL = new ArrayList<>();
    /** Надетое: не больше одной вещи на каждое место. */
    public static final Set<String> EQUIPPED = new LinkedHashSet<>();
    private static final Map<String, Item> BY_ID = new LinkedHashMap<>();

    private static Item add(String id, String name, Slot slot) {
        Item item = new Item(id, name, slot);
        ALL.add(item);
        BY_ID.put(id, item);
        return item;
    }

    public static Item byId(String id) {
        return BY_ID.get(id);
    }

    public static void toggle(Item item) {
        if (!EQUIPPED.remove(item.id)) {
            EQUIPPED.removeIf(id -> byId(id) == null || byId(id).slot == item.slot);
            EQUIPPED.add(item.id);
        }
        Config.save();
    }

    static {
        head();
        face();
        back();
        pets();
        extra();
    }

    private static void extra() {
        add("beanie", "Шапка с помпоном", Slot.HEAD).torus(31.4, 4.9, 1.5, 0xE8E8EE).dome(32, 5.2, 4, 0x2563EB)
                .dome(36, 1.6, 2.2, 0xFFFFFF).b(-1.1, 35.4, -1.1, 2.2, 0.8, 2.2, 0xFFFFFF);
        add("sombrero", "Сомбреро", Slot.HEAD).disc(0, 32.2, 0, 9.5, 0.6, 0xE0B458).torus(32.7, 9.1, 0.9, 0xC0392B)
                .cone(32.8, 38, 4.4, 2.2, 0xE0B458).disc(0, 33.4, 0, 4.6, 0.9, 0x1F8A4C);
        add("tiara", "Тиара", Slot.HEAD).torus(32, 4.6, 0.7, 0xD7DEEC)
                .curve(at(-3, 32.4, 3.6), at(0, 37.5, 5), at(3, 32.4, 3.6), 0.7, 0.7, 0xEEF2FA, false)
                .b(-0.7, 34.6, 4.2, 1.4, 1.4, 0.7, 0x38BDF8).m(2.2, 32.8, 3.9, 0.9, 0.9, 0.6, 0xF472B6);
        add("foxears", "Лисьи ушки", Slot.HEAD).curve(at(2.6, 32, 0), at(2.8, 34.5, 0), at(3.8, 37, 0), 2.8, 0.5, 0xE8741C, true)
                .curve(at(2.6, 32.4, 1.3), at(2.8, 34, 1.3), at(3.3, 35.4, 0.8), 1.2, 0.3, 0xFFF1E0, true);
        add("ninja", "Повязка ниндзя", Slot.HEAD).b(-4.6, 30, -4.6, 9.2, 1.8, 0.6, 0x222228).b(-4.6, 30, 4.4, 9.2, 1.8, 0.4, 0x222228)
                .m(4.2, 30, -4, 0.5, 1.8, 8.4, 0x222228).b(-1.8, 30.2, 4.8, 3.6, 1.4, 0.3, 0xB8BDC7)
                .curve(at(0, 30.8, -4.8), at(1.5, 30, -8), at(3, 26, -8.5), 1.2, 0.7, 0x222228, false);
        Item fire = add("firecrown", "Огненная корона", Slot.HEAD);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            double x = Math.cos(a) * 4.4;
            double z = Math.sin(a) * 4.4;
            fire.anim(BOB, i * 1.3).curve(at(x, 33, z), at(x * 1.1, 35, z * 1.1), at(x * 0.95, 36.5 + i % 3, z * 0.95),
                    1.5, 0.3, i % 2 == 0 ? 0xFF7A18 : 0xFFC02E, false);
        }
        add("eyepatch", "Повязка пирата", Slot.FACE).b(1, 26.8, 4.4, 2.8, 2.6, 0.5, 0x141418)
                .curve(at(-4.3, 31, 4.4), at(0, 30, 4.8), at(4.3, 27.5, 4.4), 0.5, 0.5, 0x141418, false);
        add("clown", "Нос клоуна", Slot.FACE).b(-1, 26.2, 4.2, 2, 2, 1.8, 0xE5252F).b(-0.6, 26.6, 6, 1.2, 1.2, 0.4, 0xFF4B55)
                .b(-0.5, 27.4, 6.3, 0.4, 0.4, 0.2, 0xFFFFFF);
        add("visor", "Неоновый визор", Slot.FACE).b(-4.6, 27, 4.4, 9.2, 2.2, 0.5, 0x0E1730).b(-4.6, 29.2, 4.5, 9.2, 0.4, 0.5, 0x22D3EE)
                .b(-4.6, 26.6, 4.5, 9.2, 0.4, 0.5, 0xD946EF).m(4.4, 27.2, -1, 0.5, 1.8, 5.6, 0x1B2745);
        Item quiver = add("quiver", "Колчан стрел", Slot.BACK);
        for (int i = 0; i < 8; i++) quiver.b(-2.8 + i * 0.6, 14 + i, -4.6, 2.6, 1.1, 2.2, i % 4 == 0 ? 0x5A3616 : 0x8B5A2B);
        for (int i = 0; i < 3; i++) {
            quiver.curve(at(1.5 + i, 22, -3.8), at(2.6 + i, 25, -3.8), at(3.4 + i * 1.2, 27.5, -3.8), 0.5, 0.5, 0xC9A26A, false)
                    .b(2.9 + i * 1.2, 26.8, -4.1, 1.2, 1.8, 0.6, i == 1 ? 0xFFFFFF : 0xE5484D);
        }
        wings("fairy", "Крылья феи", 0xA5F3FC, 0xF9A8D4);
        wings("phoenix", "Крылья феникса", 0xFFC02E, 0xE5361F);
        add("katanas", "Две катаны", Slot.BACK)
                .curve(at(-4, 14, -3.4), at(0, 19, -3.4), at(3.2, 22.6, -3.4), 0.9, 0.9, 0xC9D1DC, false)
                .curve(at(4, 14, -4.2), at(0, 19, -4.2), at(-3.2, 22.6, -4.2), 0.9, 0.9, 0xC9D1DC, false)
                .curve(at(3.2, 22.6, -3.4), at(4, 24, -3.4), at(5.4, 26, -3.4), 1.2, 1.2, 0x7F1D1D, false)
                .curve(at(-3.2, 22.6, -4.2), at(-4, 24, -4.2), at(-5.4, 26, -4.2), 1.2, 1.2, 0x1E3A8A, false);
        add("froggy", "Лягушонок", Slot.SHOULDER).b(4.6, 24, -1.6, 3.4, 2, 3, 0x4CAF50).b(4.9, 25.8, -0.4, 2.8, 1.6, 2, 0x5DC460)
                .b(4.9, 27.2, 0.4, 1.1, 1.1, 1, 0xFFFFFF).b(6.6, 27.2, 0.4, 1.1, 1.1, 1, 0xFFFFFF).b(5.2, 27.5, 1.4, 0.5, 0.6, 0.2, 0x111111)
                .b(6.9, 27.5, 1.4, 0.5, 0.6, 0.2, 0x111111).b(5.2, 26.1, 1.6, 2.2, 0.3, 0.2, 0x1B5E20);
        add("penguin", "Пингвин", Slot.SHOULDER).b(4.8, 24, -1.2, 2.8, 4.2, 2.4, 0x1F2430).b(5.2, 24.3, 1.2, 2, 3, 0.3, 0xF4F4F4)
                .b(5.1, 28.2, -0.9, 2.2, 1.6, 1.9, 0x1F2430).b(5.4, 28.8, 1, 0.5, 0.5, 0.2, 0xFFFFFF).b(6.5, 28.8, 1, 0.5, 0.5, 0.2, 0xFFFFFF)
                .b(5.8, 27.9, 1, 0.8, 0.6, 1, 0xF59E0B).b(4.9, 23.6, -0.4, 1, 0.5, 1.8, 0xF59E0B).b(6.5, 23.6, -0.4, 1, 0.5, 1.8, 0xF59E0B);
        Item hearts = add("hearts", "Сердечки", Slot.AROUND);
        for (int i = 0; i < 5; i++) {
            double y = 10 + i * 5;
            hearts.anim(ORBIT, i * Math.PI * 2 / 5).b(-1.8, y + 1.2, 12, 1.5, 1.4, 0.8, 0xFF4D7D).b(0.3, y + 1.2, 12, 1.5, 1.4, 0.8, 0xFF4D7D)
                    .b(-1.8, y + 0.4, 12, 3.6, 0.8, 0.8, 0xF43F6E).b(-1.1, y - 0.4, 12, 2.2, 0.8, 0.8, 0xF43F6E)
                    .b(-0.4, y - 1.2, 12, 0.8, 0.8, 0.8, 0xE11D5B);
        }
        Item planets = add("planets", "Планеты", Slot.AROUND);
        planets.anim(ORBIT, 0).b(-2, 20, 12, 4, 4, 4, 0xF59E0B).b(-3.6, 21.8, 13.6, 7.2, 0.5, 0.8, 0xFDE68A)
                .anim(ORBIT, 2.1).b(-1.4, 30, 13, 2.8, 2.8, 2.8, 0x3B82F6).b(-0.6, 31, 15.8, 1.4, 1, 0.4, 0x22C55E)
                .anim(ORBIT, 4.2).b(-1.1, 9, 11, 2.2, 2.2, 2.2, 0xEF4444);
        Item notes = add("notes", "Нотки", Slot.AROUND);
        int[] tones = {0x8B5CF6, 0x38BDF8, 0x34D399, 0xFBBF24};
        for (int i = 0; i < 4; i++) {
            double y = 22 + i * 4;
            notes.anim(ORBIT, i * Math.PI / 2).b(-1.4, y, 11, 1.6, 1.2, 0.6, tones[i]).b(0, y + 0.6, 11, 0.4, 3.4, 0.6, tones[i])
                    .b(0, y + 3.4, 11, 1.8, 0.7, 0.6, tones[i]);
        }
    }

    private static double[] at(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    private static void head() {
        add("tophat", "Цилиндр", Slot.HEAD).disc(0, 32.2, 0, 6.6, 0.8, 0x1A1A1F).cone(33, 40, 4.4, 4.4, 0x23232B)
                .disc(0, 33.6, 0, 4.6, 1.4, 0xB5232B).disc(0, 40, 0, 4.4, 0.5, 0x2E2E38);
        Item crown = add("crown", "Корона", Slot.HEAD).torus(32, 4.6, 1.1, 0xD9A521).torus(33, 4.6, 1.1, 0xF5C542);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double x = Math.cos(a) * 4.6;
            double z = Math.sin(a) * 4.6;
            crown.curve(at(x, 34, z), at(x, 35.5, z), at(x * 1.08, 37, z * 1.08), 1.3, 0.4, 0xF5C542, false)
                    .b(x * 1.08 - 0.45, 33.2, z * 1.08 - 0.45, 0.9, 0.9, 0.9, i % 2 == 0 ? 0xE0313F : 0x2E9BE6);
        }
        add("santa", "Колпак Санты", Slot.HEAD).torus(31.8, 4.8, 1.7, 0xF4F4F4).cone(32.5, 37.5, 4.6, 2.2, 0xD32F2F)
                .curve(at(0, 37, 0), at(0, 41, -1), at(0, 37.5, -6), 3.8, 1.4, 0xC62828, false)
                .b(-1.3, 35.8, -7.3, 2.6, 2.6, 2.6, 0xFFFFFF).b(-1.7, 36.3, -6.9, 3.4, 1.6, 1.8, 0xF4F4F4);
        add("wizard", "Колпак волшебника", Slot.HEAD).disc(0, 32.2, 0, 7.4, 0.7, 0x3B2A8C).cone(32.9, 39.5, 4.7, 1.8, 0x4A35AF)
                .curve(at(0, 39.3, 0), at(0, 43, 0), at(1.5, 43.5, -2.5), 3.4, 0.6, 0x4A35AF, false)
                .torus(33.2, 4.7, 0.8, 0xF5C542).b(-0.4, 35.4, 4, 0.8, 2.4, 0.5, 0xFFE35A).b(-1.2, 36.2, 4, 2.4, 0.8, 0.5, 0xFFE35A)
                .b(1.6, 38, 2.8, 0.7, 0.7, 0.4, 0xFFE35A).b(-2.4, 34.6, 3.9, 0.7, 0.7, 0.4, 0xFFE35A);
        add("halo", "Нимб", Slot.HEAD).anim(BOB, 0).torus(35.5, 4.4, 0.9, 0xFFE66B).torus(35.8, 4.4, 0.6, 0xFFF6B8);
        add("devil", "Рога дьявола", Slot.HEAD)
                .curve(at(2.6, 31.8, 1.5), at(5.6, 34.5, 1.5), at(3.6, 37.8, 2.6), 1.8, 0.35, 0xC4161F, true);
        Item cat = add("cat", "Кошачьи ушки", Slot.HEAD);
        for (int i = 0; i < 8; i++) {
            double w = 3.6 - i * 0.45;
            double x = 1.2 + i * 0.3;
            cat.m(x, 32 + i * 0.55, -0.4, w, 0.55, 1.1, 0x2B2B30);
            if (i < 5) cat.m(x + 0.6, 32 + i * 0.55, 0.7, Math.max(0.4, w - 1.2), 0.55, 0.3, 0xF29BB8);
        }
        add("bunny", "Заячьи уши", Slot.HEAD)
                .curve(at(2, 32, 0), at(1.8, 37, 0.5), at(3.2, 41, -0.5), 2.2, 1.4, 0xF5F5F5, true)
                .curve(at(2, 33, 1), at(1.9, 37, 1.3), at(3, 40, 0.4), 0.8, 0.5, 0xF5A9C4, true);
        add("phones", "Наушники", Slot.HEAD)
                .curve(at(-5, 29, 0), at(0, 40, 0), at(5, 29, 0), 1.1, 1.1, 0x202027, false)
                .m(4.5, 26.4, -1.4, 1.5, 3.4, 2.8, 0x2E2E38).m(4.6, 26, -1, 1.3, 4.2, 2, 0x2E2E38).m(5.9, 27.2, -0.7, 0.4, 1.8, 1.4, 0x38BDF8);
        add("cap", "Кепка", Slot.HEAD).dome(32, 5.4, 3, 0x1E63D0).disc(0, 32, 4.6, 3.6, 0.6, 0x174FA8)
                .disc(0, 35, 0, 1, 0.5, 0xFFFFFF).b(-1.2, 32.6, 5, 2.4, 1.4, 0.5, 0xFFFFFF);
        add("cowboy", "Ковбойская шляпа", Slot.HEAD).disc(0, 32.2, 0, 7.2, 0.6, 0x7A4A22).torus(32.6, 6.8, 0.8, 0x8B5628)
                .cone(32.8, 36.8, 4.6, 3.8, 0x8B5628).disc(0, 33.2, 0, 4.7, 1, 0x3D2411).torus(36.6, 2.8, 0.9, 0x7A4A22);
        add("chef", "Колпак повара", Slot.HEAD).cone(32, 35, 4.6, 4.6, 0xEDEDED).cone(35, 37, 5.2, 6, 0xFFFFFF)
                .dome(37, 6, 3, 0xFFFFFF);
        add("viking", "Шлем викинга", Slot.HEAD).dome(32, 5.4, 4, 0x8C919B).torus(31.6, 5.2, 0.9, 0x6E737C)
                .b(-0.5, 29, 4.8, 1, 3, 0.5, 0x6E737C)
                .curve(at(4.8, 33, 0), at(9, 33.5, 0), at(8, 38, 0.5), 1.9, 0.4, 0xE9DFC4, true);
        Item party = add("party", "Праздничный колпак", Slot.HEAD);
        int[] stripes = {0xF43F8E, 0xFBBF24, 0x38BDF8, 0x34D399};
        for (int i = 0; i < 12; i++) party.disc(0, 32 + i * 0.75, 0, 3.8 - i * 0.3, 0.75, stripes[i / 2 % 4]);
        party.b(-0.8, 40.8, -0.8, 1.6, 1.6, 1.6, 0xFFFFFF);
        Item flowers = add("flowers", "Венок", Slot.HEAD).torus(31.6, 5.2, 0.9, 0x3FA34D);
        int[] petals = {0xF472B6, 0xFBBF24, 0xFFFFFF, 0x8B5CF6};
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9;
            double x = Math.cos(a) * 5.4;
            double z = Math.sin(a) * 5.4;
            int color = petals[i % 4];
            flowers.b(x - 1, 31.9, z - 0.35, 2, 0.7, 0.7, color).b(x - 0.35, 31.9, z - 1, 0.7, 0.7, 2, color)
                    .b(x - 0.4, 32.4, z - 0.4, 0.8, 0.6, 0.8, 0xFFE35A);
        }
        add("alien", "Антенны пришельца", Slot.HEAD)
                .curve(at(2, 32, 0), at(2, 36, 0), at(3.5, 37.5, 0), 0.6, 0.5, 0x4ADE80, true)
                .m(2.7, 36.8, -0.8, 1.6, 1.6, 1.6, 0xA7F3D0).m(2.4, 37.1, -0.5, 2.2, 1, 1, 0xA7F3D0);
        add("pirate", "Пиратская шляпа", Slot.HEAD).disc(0, 32.2, 0, 5.8, 0.7, 0x17171B).dome(32.8, 4.6, 3.4, 0x202026)
                .curve(at(-6, 33, 2.5), at(0, 39.5, 4.5), at(6, 33, 2.5), 2, 2, 0x17171B, false)
                .b(-1.1, 34.4, 4.9, 2.2, 1.8, 0.5, 0xF0F0F0).curve(at(-2, 33.4, 5.2), at(0, 34, 5.3), at(2, 33.4, 5.2), 0.6, 0.6, 0xF0F0F0, false);
        add("propeller", "Пропеллер", Slot.HEAD).dome(32, 5, 2.8, 0xEF4444).torus(31.8, 4.8, 0.8, 0xFBBF24)
                .b(-0.3, 34.8, -0.3, 0.6, 2.8, 0.6, 0x555560).anim(SPIN, 0).b(-6, 37.6, -0.8, 5.6, 0.4, 1.6, 0x38BDF8)
                .b(0.4, 37.6, -0.8, 5.6, 0.4, 1.6, 0x34D399).b(-0.6, 37.4, -0.6, 1.2, 0.9, 1.2, 0xFFFFFF);
        add("antlers", "Рога оленя", Slot.HEAD)
                .curve(at(2.2, 32, 0), at(3, 36, 0), at(7, 39.5, 0), 1.3, 0.5, 0x9A6B3C, true)
                .curve(at(3.2, 34.8, 0), at(5.5, 35, 0), at(6.6, 36.8, 1), 0.8, 0.35, 0xAD7E4C, true)
                .curve(at(3.8, 36.5, 0), at(2.6, 38, 0), at(3, 40, 0), 0.8, 0.35, 0xAD7E4C, true);
        add("frog", "Шапка-лягушка", Slot.HEAD).dome(32, 5.6, 3, 0x55B947)
                .m(1.4, 34, 1.2, 2.6, 2.8, 2.4, 0x6BD45C).m(1.8, 33.7, 1.6, 1.8, 3.4, 1.6, 0x6BD45C)
                .m(1.9, 34.6, 3.7, 1.6, 1.7, 0.3, 0xFFFFFF).m(2.4, 34.9, 4, 0.8, 1, 0.2, 0x111111);
        add("mushroom", "Гриб", Slot.HEAD).cone(32, 34, 2.6, 2.4, 0xF1E7D0).dome(34, 6.6, 4.4, 0xD7262E)
                .m(2, 36.6, 4.3, 1.4, 1.2, 0.8, 0xFFFFFF).b(-0.8, 38.2, -0.8, 1.6, 0.4, 1.6, 0xFFFFFF)
                .m(4.6, 35.6, -1, 0.8, 1.2, 1.4, 0xFFFFFF);
    }

    private static void face() {
        add("glasses", "Очки", Slot.FACE).m(0.5, 27, 4.6, 3, 0.5, 0.4, 0x22222A).m(0.5, 29, 4.6, 3, 0.5, 0.4, 0x22222A)
                .m(0.5, 27.5, 4.6, 0.5, 1.5, 0.4, 0x22222A).m(3, 27.5, 4.6, 0.5, 1.5, 0.4, 0x22222A).b(-0.5, 28.5, 4.6, 1, 0.5, 0.4, 0x22222A)
                .m(3.5, 28.5, 0, 1, 0.5, 5, 0x22222A);
        add("shades", "Тёмные очки", Slot.FACE).m(0.4, 27, 4.5, 3.4, 2.4, 0.5, 0x0B0B10).b(-0.5, 28.8, 4.5, 1, 0.6, 0.5, 0x0B0B10)
                .m(1, 28.4, 5, 0.8, 0.6, 0.1, 0x8FD8FF).m(3.8, 28.8, 0, 0.6, 0.6, 5, 0x0B0B10);
        add("glasses3d", "3D-очки", Slot.FACE).b(-4.2, 26.6, 4.4, 8.4, 3.2, 0.3, 0xF2F2F2).b(-3.6, 27.2, 4.7, 3, 2, 0.2, 0xE53935)
                .b(0.6, 27.2, 4.7, 3, 2, 0.2, 0x1E88E5).m(4.2, 28.4, 0, 0.4, 0.8, 4.6, 0xF2F2F2);
        add("monocle", "Монокль", Slot.FACE).b(0.8, 29.2, 4.5, 2.4, 0.5, 0.5, 0xF5C542).b(0.8, 26.8, 4.5, 2.4, 0.5, 0.5, 0xF5C542)
                .b(0.6, 27.3, 4.5, 0.5, 1.9, 0.5, 0xF5C542).b(2.9, 27.3, 4.5, 0.5, 1.9, 0.5, 0xF5C542).b(3.2, 24.5, 4.5, 0.3, 2.8, 0.3, 0xF5C542);
        add("mustache", "Усы", Slot.FACE).m(0, 26, 4.4, 2, 1, 0.8, 0x4A2F1B).m(2, 25.6, 4.4, 1.2, 1, 0.8, 0x4A2F1B)
                .m(3, 26.2, 4.4, 0.8, 1, 0.8, 0x4A2F1B);
        add("beard", "Борода", Slot.FACE).b(-4, 23, 3.8, 8, 3, 1.4, 0xE8E8E8).b(-3, 21, 3.8, 6, 2, 1.4, 0xDCDCDC)
                .b(-1.8, 19.5, 3.8, 3.6, 1.5, 1.2, 0xD0D0D0).m(3.4, 26, 3.8, 0.8, 2.5, 1, 0xE8E8E8).b(-2, 26, 4.2, 4, 0.8, 0.8, 0xF4F4F4);
        add("mask", "Маска", Slot.FACE).b(-3, 24.5, 4.4, 6, 3, 0.8, 0x8FD3F4).b(-2.4, 25.7, 5.2, 4.8, 0.4, 0.2, 0x6BB8DE)
                .m(3, 26.6, 0, 1.3, 0.4, 4.8, 0xFFFFFF);
    }

    private static void back() {
        wings("angel", "Крылья ангела", 0xFFFFFF, 0xE6ECF5);
        wings("demon", "Крылья демона", 0x8E1620, 0x3A0A10);
        wings("butterfly", "Крылья бабочки", 0xF59E0B, 0x8B5CF6);
        Item cape = add("cape", "Плащ", Slot.BACK).b(-4, 22.5, -3, 8, 1.5, 1, 0x8B5CF6);
        for (int i = 0; i < 7; i++) cape.b(-4.2 - i * 0.2, 20.5 - i * 2, -3.2 - i * 0.55, 8.4 + i * 0.4, 2, 0.6, i == 6 ? 0xF5C542 : 0x6D43D6);
        add("backpack", "Рюкзак", Slot.BACK).b(-3.5, 14, -6, 7, 8, 4, 0x8B5A2B).b(-3, 14.5, -7, 6, 3.5, 1, 0xA56E38)
                .b(-3.5, 22, -6, 7, 1.5, 4, 0x6F4520).b(-0.6, 20, -6.4, 1.2, 2.2, 0.4, 0xF5C542).m(2, 14, -2.1, 1, 10, 0.3, 0x4A2E15);
        Item sword = add("sword", "Меч за спиной", Slot.BACK);
        for (int i = 0; i < 9; i++) sword.b(-4.5 + i, 14 + i, -3.6, 1.6, 1.6, 1, 0x7DE8E0);
        sword.b(2.5, 24.5, -3.6, 1.5, 1.5, 1, 0x8B5A2B).b(4, 26, -3.6, 1.5, 1.5, 1, 0x8B5A2B)
                .b(3.5, 23, -3.8, 1.4, 1.4, 1.4, 0xF5C542).b(1, 25.5, -3.8, 1.4, 1.4, 1.4, 0xF5C542);
        add("shield", "Щит", Slot.BACK).b(-4, 15, -3.6, 8, 8, 1, 0x3B5BDB).b(-3, 13.5, -3.6, 6, 1.5, 1, 0x3B5BDB)
                .b(-4.4, 22.5, -3.8, 8.8, 0.8, 1.2, 0xC9CED8).b(-0.8, 14.5, -4, 1.6, 8, 0.4, 0xF5C542).b(-3, 18.5, -4, 6, 1.6, 0.4, 0xF5C542);
        add("jetpack", "Ранец", Slot.BACK).m(0.6, 14, -5.5, 3, 9, 3, 0x9AA0AC).m(1.1, 23, -5, 2, 1.5, 2, 0xD64545)
                .m(1.2, 12.8, -4.9, 1.8, 1.2, 1.8, 0x444450).anim(BOB, 0).m(1.4, 10.8, -4.7, 1.4, 2, 1.4, 0xFF9F1C)
                .m(1.7, 9.2, -4.4, 0.8, 1.6, 0.8, 0xFFE35A);
        add("foxtail", "Лисий хвост", Slot.BACK)
                .curve(at(0, 13, -2), at(0, 9, -7), at(0, 13.5, -10), 2, 3.6, 0xE8741C, false)
                .curve(at(0, 13.5, -10), at(0, 15.5, -11.5), at(0, 18, -11), 3.2, 0.8, 0xFFFFFF, false);
        add("guitar", "Гитара", Slot.BACK).b(-3.5, 13, -4, 6, 5, 1.6, 0xC9772E).b(-2.5, 18, -4, 4.5, 3, 1.6, 0xC9772E)
                .b(-1.2, 15, -4.3, 2, 2, 0.3, 0x2A1708).b(0, 21, -3.8, 1.2, 7, 1, 0x4A2E15).b(-0.4, 28, -4, 2, 2.4, 1.2, 0x2A1708);
    }

    private static void wings(String id, String name, int light, int dark) {
        Item wings = add(id, name, Slot.BACK).anim(FLAP, 0);
        double[] tops = {25, 27, 28, 28, 27, 25, 23};
        double[] bottoms = {18, 17, 15, 13, 14, 16, 19};
        for (int i = 0; i < 18; i++) {
            double p = i * 6 / 17.0;
            int k = Math.min(5, (int) p);
            double top = tops[k] + (tops[k + 1] - tops[k]) * (p - k);
            double bottom = bottoms[k] + (bottoms[k + 1] - bottoms[k]) * (p - k) - (i % 3 == 0 ? 0.8 : 0);
            double middle = (top + bottom) / 2;
            double x = 1 + i * 0.75;
            wings.m(x, middle, -3.2, 0.75, top - middle, 0.6, light).m(x, bottom, -3.2, 0.75, middle - bottom, 0.6, dark);
        }
    }

    private static void pets() {
        add("parrot", "Попугай", Slot.SHOULDER).b(4.8, 24, -1, 2.6, 3.4, 2.4, 0xE53935).b(5, 27.4, -0.6, 2.2, 2.2, 2.2, 0xEF5350)
                .b(5.6, 27.8, 1.6, 1, 0.9, 1, 0xFBBF24).b(4.4, 24.6, -1, 0.4, 2.4, 2.2, 0x1E88E5).b(7.4, 24.6, -1, 0.4, 2.4, 2.2, 0x1E88E5)
                .b(5.6, 23, -2.2, 1, 3, 1, 0x1E88E5).b(5, 28.6, 1.5, 0.5, 0.5, 0.2, 0x111111).b(6.7, 28.6, 1.5, 0.5, 0.5, 0.2, 0x111111);
        add("kitten", "Котик", Slot.SHOULDER).b(4.6, 24, -2, 3, 2.4, 3.6, 0xE89B4A).b(4.6, 25.6, 0.8, 3, 2.8, 2.4, 0xF0A95C)
                .b(4.6, 28.4, 1.4, 0.9, 1, 0.8, 0xE89B4A).b(6.7, 28.4, 1.4, 0.9, 1, 0.8, 0xE89B4A).b(5, 26.8, 3.2, 0.6, 0.7, 0.2, 0x1B5E20)
                .b(6.6, 26.8, 3.2, 0.6, 0.7, 0.2, 0x1B5E20).b(5.8, 26.1, 3.2, 0.6, 0.4, 0.2, 0xF48FB1).b(5.7, 25, -3, 0.8, 3, 0.8, 0xD6873A);
        add("slime", "Слайм", Slot.SHOULDER).anim(BOB, 0).b(4.4, 24.5, -1.8, 3.8, 3.8, 3.8, 0x66D96A)
                .b(4.9, 26.6, 2, 0.9, 0.9, 0.2, 0x14361A).b(6.8, 26.6, 2, 0.9, 0.9, 0.2, 0x14361A).b(6, 25.3, 2, 0.8, 0.5, 0.2, 0x14361A);
        add("owl", "Совёнок", Slot.SHOULDER).b(4.6, 24, -1.2, 3.2, 4.4, 2.6, 0x8D6E4C).b(5.1, 24.4, 1.4, 2.2, 2, 0.2, 0xD7C3A0)
                .b(4.8, 26.8, 1.4, 1.3, 1.3, 0.2, 0xFFFFFF).b(6.3, 26.8, 1.4, 1.3, 1.3, 0.2, 0xFFFFFF).b(5.2, 27.1, 1.6, 0.6, 0.7, 0.1, 0x111111)
                .b(6.6, 27.1, 1.6, 0.6, 0.7, 0.1, 0x111111).b(5.9, 26.3, 1.4, 0.6, 0.7, 0.6, 0xF59E0B).b(4.6, 28.4, -0.4, 0.8, 1, 0.8, 0x6D5238)
                .b(7, 28.4, -0.4, 0.8, 1, 0.8, 0x6D5238);
        Item cubes = add("cubes", "Кубики вокруг", Slot.AROUND);
        int[] colors = {0x8B5CF6, 0x38BDF8, 0x34D399, 0xF472B6, 0xFBBF24, 0xF87171};
        for (int i = 0; i < 6; i++) cubes.anim(ORBIT, i * Math.PI / 3).b(-1, 14 + i % 3 * 4, 12, 2, 2, 2, colors[i]);
        Item flies = add("fireflies", "Светлячки", Slot.AROUND);
        for (int i = 0; i < 12; i++) flies.anim(ORBIT, i * 2.4).b(-0.4, 4 + i * 2.7, 9 + i % 4 * 2, 0.9, 0.9, 0.9, i % 2 == 0 ? 0xFFF38A : 0xC8FF7A);
        add("cloud", "Тучка", Slot.AROUND).anim(BOB, 0).b(-6, 39, -3, 12, 3, 6, 0xE7ECF5).b(-4, 42, -2, 7, 2, 4, 0xF7F9FD)
                .b(-8, 39.5, -2, 2, 2, 4, 0xD7DEEC).b(6, 39.5, -2, 2, 2, 4, 0xD7DEEC).anim(BOB, 2).b(-4, 36.5, -1, 0.8, 1.6, 0.8, 0x60A5FA)
                .b(0, 35.5, 1, 0.8, 1.6, 0.8, 0x60A5FA).b(3, 36.8, -1, 0.8, 1.6, 0.8, 0x60A5FA);
        add("dragon", "Дракончик", Slot.AROUND).anim(ORBIT, 0).b(-1.5, 30, 11, 3, 3, 5, 0x7C3AED).b(-1.6, 31, 16, 3.2, 3, 3, 0x8B5CF6)
                .b(-1.3, 34, 16.5, 0.7, 1.4, 0.7, 0xF5C542).b(0.6, 34, 16.5, 0.7, 1.4, 0.7, 0xF5C542).b(-0.7, 30.5, 7, 1.4, 1.4, 4, 0x6D28D9)
                .b(-6, 32.5, 12, 4.5, 0.6, 3, 0xC4B5FD).b(1.5, 32.5, 12, 4.5, 0.6, 3, 0xC4B5FD);
    }

    // ---------- построение граней ----------

    private static final int[][] FACES = {{3, 2, 6, 7}, {0, 4, 5, 1}, {4, 7, 6, 5}, {0, 1, 2, 3}, {1, 5, 6, 2}, {0, 3, 7, 4}};
    private static final float[] SHADE = {1f, 0.55f, 0.88f, 0.8f, 0.7f, 0.7f};

    private static final float TILE = 0.7f;

    private static void tiles(float[] a, float[] b, float[] c, float[] d, Cube cube, float shade, int side,
                              Sink sink) {
        int nu = count(a, b);
        int nv = count(a, d);
        int seed = (int) (cube.x * 31 + cube.y * 57 + cube.z * 91) + side * 13;
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                int noise = Math.floorMod((seed + i * 7 + j * 17) * 1103515245 >> 8, 5);
                float k = shade * (0.9f + noise * 0.05f);
                int color = 0xFF000000 | (channel(cube.color >> 16, k) << 16) | (channel(cube.color >> 8, k) << 8)
                        | channel(cube.color, k);
                float u0 = i / (float) nu;
                float u1 = (i + 1) / (float) nu;
                float v0 = j / (float) nv;
                float v1 = (j + 1) / (float) nv;
                sink.face(new float[][]{mix(a, b, c, d, u0, v0), mix(a, b, c, d, u1, v0), mix(a, b, c, d, u1, v1),
                        mix(a, b, c, d, u0, v1)}, color);
            }
        }
    }

    private static int count(float[] from, float[] to) {
        float x = to[0] - from[0];
        float y = to[1] - from[1];
        float z = to[2] - from[2];
        return Math.max(1, Math.min(10, Math.round((float) Math.sqrt(x * x + y * y + z * z) / TILE)));
    }

    private static int channel(int value, float k) {
        return Math.min(255, (int) ((value & 255) * k));
    }

    private static float[] mix(float[] a, float[] b, float[] c, float[] d, float u, float v) {
        float[] out = new float[3];
        for (int n = 0; n < 3; n++) {
            float top = a[n] + (b[n] - a[n]) * u;
            float low = d[n] + (c[n] - d[n]) * u;
            out[n] = top + (low - top) * v;
        }
        return out;
    }

    /**
     * Отдаёт грани вещи. headYaw - поворот головы относительно тела (радианы),
     * pitch - наклон головы, crouch - насколько опустить на приседе.
     */
    public static void build(Item item, float time, float headYaw, float pitch, float crouch, Sink sink) {
        boolean onHead = item.slot == Slot.HEAD || item.slot == Slot.FACE;
        for (Cube c : item.cubes) {
            float[][] p = new float[8][];
            for (int i = 0; i < 8; i++) {
                float x = c.x + ((i == 1 || i == 2 || i == 5 || i == 6) ? c.w : 0);
                float y = c.y + ((i == 2 || i == 3 || i == 6 || i == 7) ? c.h : 0);
                float z = c.z + (i >= 4 ? c.d : 0);
                switch (c.anim) {
                    case FLAP -> {
                        float a = 0.3f + 0.3f * (float) Math.sin(time * 3f);
                        z -= Math.abs(x) * (float) Math.sin(a);
                        x *= (float) Math.cos(a);
                    }
                    case SPIN -> {
                        float a = time * 9f;
                        float nx = x * (float) Math.cos(a) - z * (float) Math.sin(a);
                        z = x * (float) Math.sin(a) + z * (float) Math.cos(a);
                        x = nx;
                    }
                    case ORBIT -> {
                        float a = time * 1.1f + c.phase;
                        float nx = x * (float) Math.cos(a) - z * (float) Math.sin(a);
                        z = x * (float) Math.sin(a) + z * (float) Math.cos(a);
                        x = nx;
                        y += (float) Math.sin(time * 2f + c.phase) * 1.5f;
                    }
                    case BOB -> y += (float) Math.sin(time * 2.5f + c.phase) * 0.6f;
                    default -> { }
                }
                if (onHead) {
                    // наклон и поворот вместе с головой вокруг шеи
                    float up = y - 24f;
                    float ny = up * (float) Math.cos(pitch) - z * (float) Math.sin(pitch);
                    z = z * (float) Math.cos(pitch) + up * (float) Math.sin(pitch);
                    y = 24f + ny;
                    float nx = x * (float) Math.cos(headYaw) + z * (float) Math.sin(headYaw);
                    z = -x * (float) Math.sin(headYaw) + z * (float) Math.cos(headYaw);
                    x = nx;
                }
                if (item.slot != Slot.AROUND) y -= crouch;
                p[i] = new float[]{x, y, z};
            }
            for (int f = 0; f < 6; f++) {
                tiles(p[FACES[f][0]], p[FACES[f][1]], p[FACES[f][2]], p[FACES[f][3]], c, SHADE[f], f, sink);
            }
        }
    }
}
