package ru.rwvisual;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.realms.gui.screen.RealmsMainScreen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Главное меню клиента: кнопки слева, персонаж по центру, аккаунты и скины справа. */
public class MainMenuScreen extends Screen {
    private record Item(String title, Runnable action) {}

    private final float[] hover = new float[12];
    private long lastFrame = System.nanoTime();
    private String problem = "";
    private boolean picking;

    public MainMenuScreen() {
        super(Text.literal("MinusVisual"));
    }

    private List<Item> items() {
        List<Item> list = new ArrayList<>();
        list.add(new Item("Одиночная игра", () -> client.setScreen(new SelectWorldScreen(this))));
        list.add(new Item("Сетевая игра", () -> client.setScreen(new ServerScreen(this))));
        list.add(new Item("Realms", () -> client.setScreen(new RealmsMainScreen(this))));
        if (FabricLoader.getInstance().isModLoaded("modmenu")) list.add(new Item("Моды", this::openMods));
        list.add(new Item("Мастерская", () -> client.setScreen(new WorkshopScreen(this))));
        list.add(new Item("Настройки игры", () -> client.setScreen(new OptionsScreen(this, client.options))));
        list.add(new Item("Выйти из игры", () -> client.scheduleStop()));
        return list;
    }

    /** Mod Menu вызываем через его API, чтобы мод собирался и без него. */
    private void openMods() {
        try {
            Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                    .getMethod("createModsScreen", Screen.class)
                    .invoke(null, this);
            client.setScreen((Screen) screen);
        } catch (Exception e) {
            problem = "Не удалось открыть список модов";
        }
    }

    private int buttonWidth() {
        return Math.max(100, Math.min(150, width / 4));
    }

    private int buttonY(int index, int count) {
        return height / 2 - count * 13 + index * 26;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Backdrop.render(ctx, width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, 22f, 0f);
        ctx.getMatrices().scale(2.2f, 2.2f, 1f);
        Ui.center(ctx, "✦ MinusVisual", 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().pop();

        SkinModel.draw(ctx, Skins.current(), width / 2f, height, height / 44f, mouseX, mouseY);

        List<Item> list = items();
        int bw = buttonWidth();
        for (int i = 0; i < list.size(); i++) {
            button(ctx, i, 14, buttonY(i, list.size()), bw, list.get(i).title(), mouseX, mouseY, dt);
        }
        int rx = width - bw - 14;
        button(ctx, 8, rx, height / 2 - 26, bw, "Аккаунты", mouseX, mouseY, dt);
        button(ctx, 9, rx, height / 2, bw, "Скины", mouseX, mouseY, dt);
        String name = Accounts.current.isEmpty() ? Accounts.launcherName() : Accounts.current;
        Ui.center(ctx, "Вы играете как " + name, rx + bw / 2, height / 2 + 28, 0xFFBBB9CC);

        Ui.draw(ctx, "Minecraft 1.21.4", 8, height - 14, 0xFF8C8AA0);
        Ui.draw(ctx, "Классическое меню", 100, height - 14, 0xFF8C8AA0);
        // переключатель снежного режима справа вверху
        boolean onSnow = inside(mouseX, mouseY, width - 34, 8, 24, 24);
        Ui.round(ctx, width - 35, 7, 26, 26, 13, Config.accent());
        Ui.round(ctx, width - 34, 8, 24, 24, 12, Snow.on() || onSnow ? Anim.mix(0xF0151320, Config.accent(), 0.8f) : 0xF0151320);
        Snow.icon(ctx, width - 22, 20, 0xFFFFFFFF);
        Snow.cap(ctx, width - 34, 9, 24);
        if (onSnow) {
            String tip = Snow.on() ? "Выключить снег" : "Снежный режим";
            Ui.draw(ctx, tip, width - 40 - Ui.width(tip), 16, 0xFFFFFFFF);
        }
        // тележка магазина рядом со снежинкой
        boolean onShop = inside(mouseX, mouseY, width - 64, 8, 24, 24);
        Ui.round(ctx, width - 65, 7, 26, 26, 13, Config.accent());
        Ui.round(ctx, width - 64, 8, 24, 24, 12, onShop ? Anim.mix(0xF0151320, Config.accent(), 0.8f) : 0xF0151320);
        Snow.cart(ctx, width - 52, 20, 0xFFFFFFFF);
        Snow.cap(ctx, width - 64, 9, 24);
        if (onShop) Ui.draw(ctx, "Магазин", width - 70 - Ui.width("Магазин"), 16, 0xFFFFFFFF);
        // выбор фона справа внизу
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 300f);
        button(ctx, 10, width - 118, height - 30, 104, "Фон: " + Backdrop.NAMES[Backdrop.current()], mouseX, mouseY, dt);
        if (picking) {
            Ui.round(ctx, width - 178, height - 142, 170, 106, 10, 0xF0121119);
            for (int i = 0; i < Backdrop.NAMES.length; i++) {
                int px = width - 172 + i % 2 * 81;
                int py = height - 137 + i / 2 * 20;
                boolean over = inside(mouseX, mouseY, px, py, 77, 17);
                Ui.round(ctx, px, py, 77, 17, 6, i == Backdrop.current() ? Config.accent()
                        : over ? 0xFF3A3650 : 0xFF232033);
                Ui.center(ctx, Backdrop.NAMES[i], px + 38, py + 4, 0xFFFFFFFF);
            }
        }
        ctx.getMatrices().pop();
        Ui.center(ctx, problem, width / 2, 46, 0xFFFF8888);
    }

    private void button(DrawContext ctx, int id, int x, int y, int w, String text, int mx, int my, float dt) {
        boolean over = inside(mx, my, x, y, w, 22);
        hover[id] = Anim.approach(hover[id], over ? 1f : 0f, 14f, dt);
        int color = Config.accent();
        float grow = hover[id] * 4f;
        Ui.round(ctx, x - 1, y - 1, w + 2 + grow, 24, 11, Config.alpha(color, 0.9f));
        Ui.round(ctx, x, y, w + grow, 22, 10, Anim.mix(0xF0151320, color, 0.18f + 0.75f * hover[id]));
        Snow.cap(ctx, x, y, (int) (w + grow));
        Ui.center(ctx, text, (int) (x + (w + grow) / 2), y + 7, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (picking) {
            for (int i = 0; i < Backdrop.NAMES.length; i++) {
                if (inside(mx, my, width - 172 + i % 2 * 81, height - 137 + i / 2 * 20, 77, 17)) {
                    Config.background = i;
                    Module.SNOW.enabled = false;
                    Config.save();
                    return true;
                }
            }
            picking = false;
            return true;
        }
        if (inside(mx, my, width - 64, 8, 24, 24)) {
            client.setScreen(new ShopScreen(this));
            return true;
        }
        if (inside(mx, my, width - 34, 8, 24, 24)) {
            Snow.toggle();
            return true;
        }
        if (inside(mx, my, width - 118, height - 30, 104, 22)) {
            picking = true;
            return true;
        }
        List<Item> list = items();
        int bw = buttonWidth();
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, 14, buttonY(i, list.size()), bw, 22)) {
                list.get(i).action().run();
                return true;
            }
        }
        int rx = width - bw - 14;
        if (inside(mx, my, rx, height / 2 - 26, bw, 22)) client.setScreen(new AccountScreen(this));
        if (inside(mx, my, rx, height / 2, bw, 22)) client.setScreen(new SkinScreen(this));
        int classic = Ui.width("Классическое меню");
        if (inside(mx, my, 100, height - 16, classic, 14)) {
            Module.MAIN_MENU.enabled = false;
            Config.save();
            client.setScreen(new TitleScreen());
        }
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
