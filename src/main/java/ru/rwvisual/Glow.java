package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Свечение брони и инструментов и цвет при ударе. */
public final class Glow {
    public static final String[] STYLES = {"Радуга", "Перелив", "Волна", "Пульс", "Огонь", "Лёд", "Молния",
            "Галактика", "Золото", "Яд", "Кровь", "Блик", "Искры", "Ровное"};
    public static final int[] SWATCHES = {0xFF3B3B, 0xFF9124, 0xFFE83B, 0x3BFF6A, 0x35F2E0, 0x3B7BFF,
            0x9B5CF6, 0xFF5CC8, 0xFFFFFF, 0x222222};

    /** 0 - моя броня, 1 - броня противника, 2 - мои инструменты, 3 - инструменты противника. */
    public static final Set[] SETS = {new Set(), new Set(), new Set(), new Set()};

    public static final class Set {
        public boolean on = true;
        public int style;
        public int color = 0x9B5CF6;
        public int color2 = 0x35F2E0;
        public float power = 0.6f;
        public float speed = 1f;
    }

    // ---------- цвет при ударе ----------

    public static int hitRgb = 0xFF3B3B;
    public static int critRgb = 0xFFE83B;
    public static float hitPower = 0.8f;
    public static float hitTime = 0.4f;

    private record Hit(long time, boolean crit) {}

    private static final Map<Integer, Hit> HITS = new HashMap<>();

    public static void hit(LivingEntity target, boolean crit) {
        long now = System.currentTimeMillis();
        HITS.values().removeIf(h -> now - h.time > 3000);
        HITS.put(target.getId(), new Hit(now, crit));
    }

    private static boolean hidden(LivingEntity entity) {
        return entity != MinecraftClient.getInstance().player && entity.isInvisible();
    }

    /** Цвет удара с прозрачностью или 0. part: 1 - скин, 2 - броня. */
    public static int hitColor(LivingEntity entity, int part) {
        Module m = Module.HIT_COLOR;
        if (!m.enabled || entity == null || hidden(entity)) return 0;
        // варианты: всё, скин, броня
        if (m.option != 0 && m.option != part) return 0;
        Hit hit = HITS.get(entity.getId());
        if (hit == null) return 0;
        float age = (System.currentTimeMillis() - hit.time) / (hitTime * 1000f);
        if (age >= 1f) return 0;
        float alpha = hitPower * (age < 0.5f ? 1f : (1f - age) * 2f);
        return Config.alpha(hit.crit ? critRgb : hitRgb, Math.max(0.03f, alpha));
    }

    /** Окрашиваем скин: умножаем цвет модели на цвет удара. */
    public static int skin(LivingEntity entity, int original) {
        int tint = hitColor(entity, 1);
        if (tint == 0) return original;
        float k = (tint >>> 24) / 255f;
        int result = original & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            float mul = 1f - k + k * ((tint >> shift) & 255) / 255f;
            result |= (int) (((original >> shift) & 255) * mul) << shift;
        }
        return result;
    }

    // ---------- перехват отрисовки ----------

    private static final float NEAR = 0.998f;
    /** Счётчики для строки проверки в меню. */
    private static long armorCalls;
    private static long toolCalls;
    private static long points;

    public static String check() {
        return "Проверка: броня " + mark(armorCalls) + "  меч " + mark(toolCalls) + "  слой " + mark(points);
    }

    private static String mark(long count) {
        return count > 0 ? "да" : "нет";
    }

    /** Слои брони и их картинки, заполняется из миксина RenderLayer. */
    private static final Map<RenderLayer, Identifier> ARMOR = new HashMap<>();
    private static final List<Wrap> STACK = new ArrayList<>();
    private static final Identifier BLOCKS = Identifier.ofVanilla("textures/atlas/blocks.png");

    public static void armorLayer(RenderLayer layer, Identifier texture) {
        if (layer != null) ARMOR.put(layer, texture);
    }

    public static VertexConsumerProvider armor(VertexConsumerProvider provider, LivingEntity entity) {
        armorCalls++;
        int hit = hitColor(entity, 2);
        Set set = null;
        if (hit == 0 && Module.GLOW.enabled && entity instanceof PlayerEntity && !hidden(entity)) {
            set = SETS[entity == MinecraftClient.getInstance().player ? 0 : 1];
            if (!set.on) set = null;
        }
        return push(provider, hit == 0 && set == null ? null : new Wrap(provider, set, hit, false));
    }

    public static VertexConsumerProvider tool(VertexConsumerProvider provider, LivingEntity entity, ItemStack stack) {
        toolCalls++;
        Set set = null;
        if (Module.GLOW.enabled && entity instanceof PlayerEntity && stack != null && isTool(stack) && !hidden(entity)) {
            set = SETS[entity == MinecraftClient.getInstance().player ? 2 : 3];
            if (!set.on) set = null;
        }
        return push(provider, set == null ? null : new Wrap(provider, set, 0, true));
    }

    static boolean isTool(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.AXES)
                || stack.isIn(ItemTags.SHOVELS) || stack.isIn(ItemTags.HOES) || stack.isOf(Items.MACE);
    }

    private static VertexConsumerProvider push(VertexConsumerProvider provider, Wrap wrap) {
        if (STACK.size() > 8) STACK.clear();
        STACK.add(wrap);
        return wrap == null ? provider : wrap;
    }

    /** Закончили рисовать: накладываем светящийся слой поверх. */
    public static void end() {
        if (STACK.isEmpty()) return;
        Wrap wrap = STACK.remove(STACK.size() - 1);
        if (wrap != null) wrap.flush();
    }

    private static final class Wrap implements VertexConsumerProvider {
        private final VertexConsumerProvider base;
        private final Set set;
        private final int hit;
        private final boolean item;
        private final Map<Identifier, Record> records = new LinkedHashMap<>();

        Wrap(VertexConsumerProvider base, Set set, int hit, boolean item) {
            this.base = base;
            this.set = set;
            this.hit = hit;
            this.item = item;
        }

        @Override
        public VertexConsumer getBuffer(RenderLayer layer) {
            VertexConsumer consumer = base.getBuffer(layer);
            Identifier texture = item ? (layer.toString().contains("glint") ? null : BLOCKS) : ARMOR.get(layer);
            if (texture == null || layer == RenderLayer.getDebugQuads()) return consumer;
            return new Copy(consumer, records.computeIfAbsent(texture, key -> new Record()));
        }

        void flush() {
            if (records.isEmpty()) return;
            // сначала дорисовываем саму вещь, иначе она закроет свечение
            if (base instanceof VertexConsumerProvider.Immediate immediate) immediate.draw();
            float time = (System.currentTimeMillis() % 100_000L) / 1000f * (set == null ? 1f : set.speed);
            for (Map.Entry<Identifier, Record> entry : records.entrySet()) {
                VertexConsumer out = base.getBuffer(RenderLayer.getEyes(entry.getKey()));
                Record r = entry.getValue();
                for (int i = 0; i + 8 <= r.size; i += 8) {
                    float[] d = r.data;
                    points++;
                    int color = set == null ? hit : color(set, d[i], d[i + 1], d[i + 2], time);
                    // чуть ближе к камере: броня рисуется со сдвигом вперёд и закрывала свечение.
                    // Камера в нуле, поэтому на экране картинка не смещается
                    out.vertex(d[i] * NEAR, d[i + 1] * NEAR, d[i + 2] * NEAR).color(color).texture(d[i + 3], d[i + 4])
                            .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(d[i + 5], d[i + 6], d[i + 7]);
                }
            }
        }
    }

    private static final class Record {
        float[] data = new float[8 * 256];
        int size;

        void add(float x, float y, float z) {
            if (size + 8 > data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size] = x;
            data[size + 1] = y;
            data[size + 2] = z;
            size += 8;
        }
    }

    /** Рисует как обычно и попутно запоминает вершины. */
    private static final class Copy implements VertexConsumer {
        private final VertexConsumer to;
        private final Record record;

        Copy(VertexConsumer to, Record record) {
            this.to = to;
            this.record = record;
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            record.add(x, y, z);
            to.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            to.color(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            if (record.size >= 8) {
                record.data[record.size - 5] = u;
                record.data[record.size - 4] = v;
            }
            to.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            to.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            to.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            if (record.size >= 8) {
                record.data[record.size - 3] = x;
                record.data[record.size - 2] = y;
                record.data[record.size - 1] = z;
            }
            to.normal(x, y, z);
            return this;
        }
    }

    // ---------- цвета эффектов ----------

    private static int color(Set s, float x, float y, float z, float t) {
        float p = y + x * 0.5f + z * 0.3f;
        float noise = sin(x * 13 + t * 4) * sin(y * 11 - t * 5) * sin(z * 12 + t * 3);
        int rgb = s.color;
        float a = 1f;
        switch (s.style) {
            case 0 -> rgb = java.awt.Color.HSBtoRGB(frac(p * 0.8f - t * 0.4f), 0.85f, 1f);
            case 1 -> rgb = mix(s.color, s.color2, 0.5f + 0.5f * sin(p * 5 - t * 3));
            case 2 -> {
                float k = 0.5f + 0.5f * sin(p * 10 - t * 6);
                rgb = mix(s.color, s.color2, k * k * k);
            }
            case 3 -> a = 0.25f + 0.75f * Math.abs(sin(t * 3));
            case 4 -> rgb = mix(0xFF2A00, 0xFFD21F, 0.5f + 0.5f * sin(y * 9 - t * 7 + noise * 3));
            case 5 -> rgb = mix(0x2FA8FF, 0xF2FDFF, 0.5f + noise * 0.8f);
            case 6 -> {
                boolean flash = sin(x * 7 + y * 17 + t * 11) * sin(y * 5 - t * 23) > 0.75f;
                rgb = flash ? 0xFFFFFF : s.color;
                a = flash ? 1f : 0.35f;
            }
            case 7 -> {
                boolean star = sin(x * 41 + t) * sin(y * 37 - t * 1.3f) * sin(z * 43 + t * 0.7f) > 0.6f;
                rgb = star ? 0xFFFFFF : mix(0x3A1CC4, 0xD13BFF, 0.5f + 0.5f * sin(p * 4 + t * 1.5f));
            }
            case 8 -> rgb = frac(p * 0.7f - t * 0.6f) < 0.15f ? 0xFFFFF0 : mix(0xE09000, 0xFFE45C, 0.5f + noise);
            case 9 -> rgb = mix(0x39FF14, 0x4B0082, 0.5f + 0.5f * sin(p * 7 - t * 2 + noise * 4));
            case 10 -> rgb = mix(0x3A0000, 0xE60000, 0.5f + 0.5f * sin(y * 8 + t * 2.5f + sin(x * 6) * 2));
            case 11 -> {
                boolean stripe = frac(p * 0.6f - t * 0.7f) < 0.13f;
                rgb = stripe ? 0xFFFFFF : s.color;
                a = stripe ? 1f : 0.18f;
            }
            case 12 -> {
                boolean spark = sin(x * 53 + t * 9) * sin(y * 47 - t * 7) * sin(z * 59 + t * 5) > 0.45f;
                rgb = spark ? 0xFFFFFF : s.color;
                a = spark ? 1f : 0.2f;
            }
            default -> {
            }
        }
        return Config.alpha(rgb, a * s.power);
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    private static int mix(int a, int b, float k) {
        k = Math.max(0f, Math.min(1f, k));
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (a >> shift) & 255;
            int to = (b >> shift) & 255;
            result |= (int) (from + (to - from) * k) << shift;
        }
        return result;
    }
}
