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
    }

    private static void head() {
        add("tophat", "Цилиндр", Slot.HEAD).b(-6, 32.4, -6, 12, 1, 12, 0x1A1A1F).b(-4, 33.4, -4, 8, 7, 8, 0x23232B)
                .b(-4.2, 34, -4.2, 8.4, 1.6, 8.4, 0xB5232B);
        Item crown = add("crown", "Корона", Slot.HEAD).b(-4.5, 32, -4.5, 9, 2, 9, 0xF5C542);
        for (double x : new double[]{-4.5, -0.75, 3}) {
            crown.b(x, 34, 3, 1.5, 2.5, 1.5, 0xF5C542).b(x, 34, -4.5, 1.5, 2.5, 1.5, 0xF5C542);
        }
        crown.m(3, 34, -0.75, 1.5, 2.5, 1.5, 0xF5C542).b(-1, 32.5, 4.5, 2, 1.2, 0.5, 0xE0313F);
        add("santa", "Колпак Санты", Slot.HEAD).b(-4.8, 31.5, -4.8, 9.6, 2, 9.6, 0xF4F4F4)
                .b(-4, 33.5, -4, 8, 2.5, 8, 0xD32F2F).b(-3, 36, -3.5, 6, 2.5, 6, 0xD32F2F)
                .b(-2, 38.5, -4, 4, 2, 4, 0xD32F2F).b(-1.5, 38, -7, 3, 3, 3, 0xFFFFFF);
        add("wizard", "Колпак волшебника", Slot.HEAD).b(-7, 32, -7, 14, 1, 14, 0x3B2A8C)
                .b(-4.5, 33, -4.5, 9, 3, 9, 0x4A35AF).b(-3.2, 36, -3.6, 6.4, 3, 6.4, 0x4A35AF)
                .b(-2, 39, -3, 4, 3, 4, 0x4A35AF).b(-1, 42, -2.8, 2, 2.5, 2, 0x4A35AF)
                .b(-0.8, 34, 4.5, 1.6, 1.6, 0.3, 0xFFE35A).b(1.2, 37, 2.8, 1, 1, 0.3, 0xFFE35A);
        Item halo = add("halo", "Нимб", Slot.HEAD).anim(BOB, 0);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            halo.b(Math.cos(a) * 4.5 - 0.9, 35.5, Math.sin(a) * 4.5 - 0.9, 1.8, 1, 1.8, 0xFFE66B);
        }
        add("devil", "Рога дьявола", Slot.HEAD).m(2, 32, 1, 2, 2, 2, 0xB3121B).m(3, 34, 1.25, 1.5, 2, 1.5, 0xD51F28)
                .m(3.5, 36, 1.5, 1, 2, 1, 0xF04B3A);
        add("cat", "Кошачьи ушки", Slot.HEAD).m(1.5, 32, 0, 3, 1.5, 1.5, 0x2B2B30).m(2, 33.5, 0, 2.5, 1.5, 1.5, 0x2B2B30)
                .m(3, 35, 0, 1.5, 1, 1.5, 0x2B2B30).m(2.3, 32.5, 1.5, 1.4, 1.8, 0.3, 0xF29BB8);
        add("bunny", "Заячьи уши", Slot.HEAD).m(1, 32, -0.5, 2.4, 8, 1.2, 0xF5F5F5).m(1.6, 33, 0.7, 1.2, 6, 0.3, 0xF5A9C4);
        add("phones", "Наушники", Slot.HEAD).b(-5.5, 32, -1, 11, 1, 2, 0x202027).m(4.5, 29, -1, 1, 3, 2, 0x202027)
                .m(4.5, 26, -2, 1.8, 4, 4, 0x2E2E38).m(6.3, 27, -1, 0.5, 2, 2, 0x38BDF8);
        add("cap", "Кепка", Slot.HEAD).b(-4.6, 31, -4.6, 9.2, 2.6, 9.2, 0x1E63D0).b(-4, 31, 4.6, 8, 0.8, 4, 0x174FA8)
                .b(-1, 33.6, -1, 2, 0.7, 2, 0xFFFFFF).b(-1.5, 31.5, 4.6, 3, 1.6, 0.3, 0xFFFFFF);
        add("cowboy", "Ковбойская шляпа", Slot.HEAD).b(-7, 32, -6, 14, 0.8, 12, 0x7A4A22).m(6, 32.8, -6, 1, 1.5, 12, 0x7A4A22)
                .b(-4, 32.8, -4, 8, 4, 8, 0x8B5628).b(-4.2, 33.2, -4.2, 8.4, 1.2, 8.4, 0x3D2411);
        add("chef", "Колпак повара", Slot.HEAD).b(-4.4, 32, -4.4, 8.8, 3, 8.8, 0xEDEDED).b(-5.5, 35, -5.5, 11, 4, 11, 0xFFFFFF)
                .b(-4, 39, -4, 8, 1.5, 8, 0xF7F7F7);
        add("viking", "Шлем викинга", Slot.HEAD).b(-4.6, 30.5, -4.6, 9.2, 3, 9.2, 0x8C919B).b(-3.5, 33.5, -3.5, 7, 1.5, 7, 0x9DA2AC)
                .b(-0.6, 28, 4.6, 1.2, 3, 0.4, 0x8C919B).m(4.6, 31, -1, 2.5, 1.6, 2, 0xE9DFC4).m(6.4, 32.6, -1, 1.5, 2.4, 1.6, 0xE9DFC4)
                .m(6.8, 35, -0.8, 1, 2, 1.2, 0xF6F0DC);
        add("party", "Праздничный колпак", Slot.HEAD).b(-3.5, 32, -3.5, 7, 2, 7, 0xF43F8E).b(-2.8, 34, -2.8, 5.6, 2, 5.6, 0xFBBF24)
                .b(-2, 36, -2, 4, 2, 4, 0x38BDF8).b(-1.2, 38, -1.2, 2.4, 2, 2.4, 0x34D399).b(-0.8, 40, -0.8, 1.6, 1.6, 1.6, 0xFFFFFF);
        Item flowers = add("flowers", "Венок", Slot.HEAD);
        int[] petals = {0xF472B6, 0xFBBF24, 0xFFFFFF, 0x8B5CF6};
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            flowers.b(Math.cos(a) * 5 - 0.8, 31.5, Math.sin(a) * 5 - 0.8, 1.6, 1.6, 1.6, i % 2 == 0 ? 0x3FA34D : petals[i / 2 % 4]);
        }
        add("alien", "Антенны пришельца", Slot.HEAD).m(2, 32, 0, 0.7, 4, 0.7, 0x4ADE80).anim(BOB, 1).m(1.35, 36, -0.65, 2, 2, 2, 0xA7F3D0);
        add("pirate", "Пиратская шляпа", Slot.HEAD).b(-6, 32, -4.5, 12, 1, 9, 0x17171B).b(-5, 33, 2.5, 10, 4, 2, 0x202026)
                .b(-5, 33, -4.5, 10, 3, 2, 0x202026).b(-4, 33, -2.5, 8, 2.5, 5, 0x17171B).b(-1.2, 34, 4.5, 2.4, 2, 0.3, 0xF0F0F0)
                .m(0.3, 33.2, 4.5, 1.8, 0.6, 0.3, 0xF0F0F0);
        add("propeller", "Пропеллер", Slot.HEAD).b(-4.5, 31.5, -4.5, 9, 2.5, 9, 0xEF4444).b(-3, 34, -3, 6, 1.2, 6, 0xFBBF24)
                .b(-0.4, 35.2, -0.4, 0.8, 2.5, 0.8, 0x555560).anim(SPIN, 0).b(-6, 37.7, -0.9, 5.6, 0.5, 1.8, 0x38BDF8)
                .b(0.4, 37.7, -0.9, 5.6, 0.5, 1.8, 0x34D399).b(-0.7, 37.5, -0.7, 1.4, 1, 1.4, 0xFFFFFF);
        add("antlers", "Рога оленя", Slot.HEAD).m(2, 32, 0, 1.2, 4, 1.2, 0x9A6B3C).m(3.2, 34.5, 0, 2.5, 1, 1.2, 0x9A6B3C)
                .m(4.8, 35.5, 0, 1, 3, 1.2, 0xAD7E4C).m(1, 36, 0, 1, 3, 1.2, 0xAD7E4C).m(5.8, 37, 0, 2, 0.9, 1.2, 0xAD7E4C);
        add("frog", "Шапка-лягушка", Slot.HEAD).b(-4.6, 30.5, -4.6, 9.2, 3.5, 9.2, 0x55B947).m(1.2, 34, 1, 3, 2.6, 3, 0x6BD45C)
                .m(1.9, 34.6, 4, 1.6, 1.6, 0.3, 0xFFFFFF).m(2.3, 34.8, 4.3, 0.9, 1, 0.2, 0x111111);
        add("mushroom", "Гриб", Slot.HEAD).b(-2.5, 32, -2.5, 5, 2, 5, 0xF1E7D0).b(-6, 34, -6, 12, 2, 12, 0xD7262E)
                .b(-4.5, 36, -4.5, 9, 2, 9, 0xD7262E).b(-2, 38, -2, 4, 0.8, 4, 0xD7262E).m(2, 36, 4.5, 1.6, 1.4, 0.3, 0xFFFFFF)
                .m(3, 38, 0, 1.4, 0.3, 1.4, 0xFFFFFF);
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
        Item tail = add("foxtail", "Лисий хвост", Slot.BACK);
        for (int i = 0; i < 7; i++) {
            double s = i < 4 ? 2 + i * 0.6 : 3.8 - (i - 3) * 0.7;
            tail.b(-s / 2, 12 + i * i * 0.18, -3 - i * 1.6, s, s, 2, i > 4 ? 0xFFFFFF : 0xE8741C);
        }
        add("guitar", "Гитара", Slot.BACK).b(-3.5, 13, -4, 6, 5, 1.6, 0xC9772E).b(-2.5, 18, -4, 4.5, 3, 1.6, 0xC9772E)
                .b(-1.2, 15, -4.3, 2, 2, 0.3, 0x2A1708).b(0, 21, -3.8, 1.2, 7, 1, 0x4A2E15).b(-0.4, 28, -4, 2, 2.4, 1.2, 0x2A1708);
    }

    private static void wings(String id, String name, int light, int dark) {
        Item wings = add(id, name, Slot.BACK).anim(FLAP, 0);
        double[] tops = {25, 27, 28, 28, 27, 25, 23};
        double[] bottoms = {18, 17, 15, 13, 14, 16, 19};
        for (int i = 0; i < tops.length; i++) {
            double x = 1 + i * 2;
            double middle = (tops[i] + bottoms[i]) / 2;
            wings.m(x, middle, -3.2, 2, tops[i] - middle, 0.8, light).m(x, bottoms[i], -3.2, 2, middle - bottoms[i], 0.8, dark);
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
                float k = SHADE[f];
                int color = 0xFF000000 | ((int) (((c.color >> 16) & 255) * k) << 16)
                        | ((int) (((c.color >> 8) & 255) * k) << 8) | (int) ((c.color & 255) * k);
                sink.face(new float[][]{p[FACES[f][0]], p[FACES[f][1]], p[FACES[f][2]], p[FACES[f][3]]}, color);
            }
        }
    }
}
