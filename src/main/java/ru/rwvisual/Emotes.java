package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import org.lwjgl.glfw.GLFW;

/** Эмоции: круг выбора по зажатой клавише и позы своего персонажа. */
public final class Emotes {
    public static final String[] NAMES = {"Помахать", "Танец", "Хлопать", "Приветствие", "Дэб", "Победа",
            "Фейспалм", "Не знаю"};

    public static KeyBinding key;
    private static int current = -1;
    private static long start;
    private static Perspective previous;
    private static boolean ready = true;

    public static void tick(MinecraftClient client) {
        if (client.player == null) {
            current = -1;
            previous = null;
            return;
        }
        // круг открывается заново только после того, как клавишу отпустили
        if (client.currentScreen == null) {
            if (!key.isPressed()) {
                ready = true;
            } else if (ready && Module.EMOTES.enabled) {
                ready = false;
                client.setScreen(new Wheel());
            }
        }
        if (current < 0) return;
        // прерываем ходьбой, прыжком, ударом или по времени
        boolean moved = client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
                || client.options.leftKey.isPressed() || client.options.rightKey.isPressed()
                || client.options.jumpKey.isPressed() || client.options.attackKey.isPressed();
        if (moved || !Module.EMOTES.enabled || System.currentTimeMillis() - start > 8000) stop(client);
    }

    private static void play(MinecraftClient client, int emote) {
        current = emote;
        start = System.currentTimeMillis();
        // показываем себя спереди, потом вернём прежний вид
        if (previous == null) previous = client.options.getPerspective();
        client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
    }

    private static void stop(MinecraftClient client) {
        current = -1;
        if (previous != null) client.options.setPerspective(previous);
        previous = null;
    }

    public static void pose(ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm,
                            ModelPart rightLeg, ModelPart leftLeg) {
        if (current < 0) return;
        float t = (System.currentTimeMillis() - start) / 1000f;
        float s = (float) Math.sin(t * 6);
        switch (current) {
            case 0 -> set(rightArm, 0f, 0f, 2.5f + 0.4f * (float) Math.sin(t * 10));
            case 1 -> {
                set(rightArm, -0.6f - 0.6f * s, 0f, 1.2f + 0.8f * s);
                set(leftArm, -0.6f + 0.6f * s, 0f, -1.2f + 0.8f * s);
                set(rightLeg, 0.5f * s, 0f, 0.1f);
                set(leftLeg, -0.5f * s, 0f, -0.1f);
                head.roll = 0.25f * s;
                body.yaw = 0.15f * s;
            }
            case 2 -> {
                float clap = 0.35f * Math.abs((float) Math.sin(t * 11));
                set(rightArm, -1.4f, -0.5f + clap, 0f);
                set(leftArm, -1.4f, 0.5f - clap, 0f);
            }
            case 3 -> set(rightArm, -2.1f, -0.7f, 0f);
            case 4 -> {
                set(rightArm, -1.5f, -1.1f, 0f);
                set(leftArm, -0.2f, 0f, -2.0f);
                head.pitch = 0.5f;
                head.yaw = -0.4f;
            }
            case 5 -> {
                set(rightArm, 0f, 0f, 2.6f + 0.25f * s);
                set(leftArm, 0f, 0f, -2.6f - 0.25f * s);
                head.pitch = -0.3f;
            }
            case 6 -> {
                set(rightArm, -1.9f, -0.55f, 0f);
                head.pitch = 0.45f;
                head.yaw = 0.12f * (float) Math.sin(t * 3);
            }
            default -> {
                set(rightArm, -0.35f, 0f, 0.9f);
                set(leftArm, -0.35f, 0f, -0.9f);
                head.roll = 0.3f * (float) Math.sin(t * 2);
            }
        }
    }

    private static void set(ModelPart part, float pitch, float yaw, float roll) {
        part.pitch = pitch;
        part.yaw = yaw;
        part.roll = roll;
    }

    /** Круг выбора: держите клавишу, наведите мышь и отпустите. */
    public static class Wheel extends Screen {
        private int hover = -1;

        public Wheel() {
            super(Text.literal("Эмоции"));
        }

        @Override
        public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int cx = width / 2;
            int cy = height / 2;
            float dx = mouseX - cx;
            float dy = mouseY - cy;
            hover = -1;
            if (dx * dx + dy * dy > 24 * 24) {
                // 0 - сверху, дальше по часовой стрелке
                double angle = Math.atan2(dx, -dy);
                hover = Math.floorMod((int) Math.round(angle / (Math.PI / 4)), NAMES.length);
            }
            Ui.round(ctx, cx - 112, cy - 112, 224, 224, 112, 0x80100F18);
            for (int i = 0; i < NAMES.length; i++) {
                double angle = i * Math.PI / 4;
                int x = cx + (int) Math.round(Math.sin(angle) * 80);
                int y = cy - (int) Math.round(Math.cos(angle) * 80);
                int r = i == hover ? 30 : 27;
                Ui.round(ctx, x - r, y - r, r * 2, r * 2, r, i == hover ? Config.accent() : 0xF0232033);
                Ui.center(ctx, Ui.trim(NAMES[i], r * 2 - 2), x, y - 4, 0xFFFFFFFF);
            }
            Ui.round(ctx, cx - 24, cy - 24, 48, 48, 24, 0xF0151320);
            Ui.center(ctx, "Отмена", cx, cy - 4, hover < 0 ? 0xFFFFFFFF : 0xFF77758A);
            if (!held()) choose();
        }

        private boolean held() {
            InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(key);
            if (bound.getCode() < 0) return false;
            long window = client.getWindow().getHandle();
            if (bound.getCategory() == InputUtil.Type.MOUSE) {
                return GLFW.glfwGetMouseButton(window, bound.getCode()) == GLFW.GLFW_PRESS;
            }
            return InputUtil.isKeyPressed(window, bound.getCode());
        }

        private void choose() {
            if (client.currentScreen != this) return;
            if (hover >= 0) play(client, hover);
            client.setScreen(null);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            choose();
            return true;
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
