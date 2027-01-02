package ru.rwvisual;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.Arrays;

/** Кастомные руки: положение и размер предметов, своя анимация удара. Только внешний вид. */
public final class Hands {
    public static final int X = 0, Y = 1, Z = 2, SCALE = 3, TURN = 4;
    public static final String[] NAMES = {"Влево / вправо", "Вниз / вверх", "Дальше / ближе", "Размер", "Поворот"};
    public static final float[] MIN = {-1f, -1f, -1f, 0.2f, -180f};
    public static final float[] MAX = {1f, 1f, 1f, 1.5f, 180f};
    private static final float[] DEFAULT = {0f, 0f, 0f, 1f, 0f};

    /** 0 - правая рука на экране, 1 - левая. */
    public static final float[][] VALUES = {DEFAULT.clone(), DEFAULT.clone()};
    /** Размах своей анимации. */
    public static float power = 1f;

    /** Скорость своей анимации: 1 - как обычный взмах. */
    public static float speed = 1f;
    /** Эффект, пока не бьёшь: 0 - нет, 1 - парение, 2 - кружение. */
    public static int idle;
    /** Не даёт мечу уезжать вниз, пока восстанавливается удар. */
    public static boolean noDrop = true;

    private static int side;
    private static boolean custom;
    private static int current;
    private static final float[] LAST = new float[2];
    private static final long[] START = new long[2];
    private static final Item[] HELD = new Item[2];
    private static final long[] SWITCHED = new long[2];

    public static void reset(int hand) {
        VALUES[hand] = Arrays.copyOf(DEFAULT, DEFAULT.length);
    }

    private static int side(AbstractClientPlayerEntity player, Hand hand) {
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        return arm == Arm.RIGHT ? 0 : 1;
    }

    /** Возвращает прогресс удара для обычной анимации игры: 0, если играем свою. */
    public static float swing(float value, AbstractClientPlayerEntity player, Hand hand, ItemStack item) {
        custom = false;
        current = hand.ordinal();
        Module m = Module.CUSTOM_HAND;
        // пустая рука и карта остаются с обычной анимацией
        if (!m.enabled || item.isEmpty() || item.isOf(Items.FILLED_MAP)) return value;
        if (player.isUsingItem() && player.getActiveHand() == hand) return value;
        custom = true;
        // новый взмах: прогресс пошёл с нуля; своя анимация идёт по своим часам
        if (value > 0f && (LAST[current] == 0f || value < LAST[current] - 0.05f)) {
            START[current] = System.currentTimeMillis();
        }
        LAST[current] = value;
        return m.option == 0 ? value : 0f;
    }

    /** Игра опускает предмет после каждого удара, из-за этого анимацию не видно. */
    public static float equip(float value, AbstractClientPlayerEntity player, Hand hand) {
        if (!Module.CUSTOM_HAND.enabled || !noDrop) return value;
        int i = hand.ordinal();
        Item item = player.getStackInHand(hand).getItem();
        long now = System.currentTimeMillis();
        if (item != HELD[i]) {
            HELD[i] = item;
            SWITCHED[i] = now;
        }
        // при смене предмета обычное доставание остаётся
        return now - SWITCHED[i] < 400 ? value : 0f;
    }

    /** Сдвиг всей руки. */
    public static void move(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices) {
        side = side(player, hand);
        if (!Module.CUSTOM_HAND.enabled) return;
        float[] v = VALUES[side];
        matrices.translate(v[X], v[Y], v[Z]);
    }

    /** Анимация, поворот и размер - прямо перед отрисовкой предмета. */
    public static void item(MatrixStack matrices) {
        Module m = Module.CUSTOM_HAND;
        if (!m.enabled) return;
        float mirror = side == 0 ? 1f : -1f;
        if (custom) {
            long now = System.currentTimeMillis();
            float progress = (now - START[current]) / (300f / speed);
            if (m.option > 0 && progress < 1f) {
                animate(matrices, m.option, progress, mirror);
            } else if (idle == 1) {
                float time = now % 2000 / 2000f * MathHelper.TAU;
                matrices.translate(0f, MathHelper.sin(time) * 0.03f, 0f);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.cos(time) * 3f));
            } else if (idle == 2) {
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(now % 3000 / 3000f * 360f));
            }
        }
        float[] v = VALUES[side];
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(v[TURN]));
        matrices.scale(v[SCALE], v[SCALE], v[SCALE]);
    }

    private static void animate(MatrixStack matrices, int type, float s, float mirror) {
        // быстрый замах и плавный возврат
        float k = MathHelper.sin(MathHelper.sqrt(s) * MathHelper.PI) * power;
        switch (type) {
            case 1 -> { // плавная
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-45f * k));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(15f * k * mirror));
            }
            case 2 -> { // удар вниз
                matrices.translate(0f, 0.15f * k, -0.2f * k);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-100f * k));
            }
            case 3 -> { // вбок
                matrices.translate(-0.25f * k * mirror, 0f, -0.1f * k);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(70f * k * mirror));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45f * k * mirror));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-40f * k));
            }
            case 4 -> matrices.translate(-0.15f * k * mirror, 0.05f * k, -0.6f * k); // тычок
            case 5 -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360f * s)); // вращение
            case 7 -> { // дуга через весь экран
                matrices.translate(-0.5f * k * mirror, 0.25f * k, -0.2f * k);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(85f * k * mirror));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-55f * k));
            }
            case 8 -> { // крутка вокруг своей оси
                matrices.translate(0f, 0f, -0.25f * k);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(360f * s * mirror));
            }
            case 9 -> { // апперкот
                matrices.translate(-0.1f * k * mirror, 0.45f * k, -0.2f * k);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(70f * k));
            }
            case 10 -> { // как блок-удар в 1.7
                matrices.translate(-0.15f * k * mirror, 0.12f * k, 0f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(55f * k * mirror));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-20f * k * mirror));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-75f * k));
            }
            default -> { // без удара
            }
        }
    }
}
