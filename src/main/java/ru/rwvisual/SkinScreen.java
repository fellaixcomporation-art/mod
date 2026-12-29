package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/** Библиотека скинов: нажмите на карточку, чтобы надеть. */
public class SkinScreen extends Screen {
    private static final int W = 400;
    private static final int H = 236;
    private static final int PER_PAGE = 18;

    private final Screen parent;
    private List<String> ids = Skins.ids();
    private int page;
    private String nick = "";
    private boolean typing;

    public SkinScreen(Screen parent) {
        super(Text.literal("Скины"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Backdrop.render(ctx, width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(Config.accent(), 0.6f));
        Ui.round(ctx, x, y, W, H, 12, 0xF8100F18);
        Ui.draw(ctx, "Скины", x + 12, y + 9, 0xFFFFFFFF);
        Ui.draw(ctx, SkinLoader.status.isEmpty() ? "Скин видите только вы" : SkinLoader.status, x + 70, y + 9, 0xFF77758A);
        // скачанный в фоне скин надеваем здесь, в игровом потоке
        if (!SkinLoader.ready.isEmpty()) {
            Skins.forget(SkinLoader.ready);
            Skins.selected = SkinLoader.ready;
            Skins.slim = SkinLoader.readySlim;
            SkinLoader.ready = "";
            ids = Skins.ids();
            Config.save();
        }
        int pages = Math.max(1, (ids.size() + PER_PAGE - 1) / PER_PAGE);
        button(ctx, x + 204, y + 5, 20, "<", false);
        Ui.center(ctx, (page + 1) + " / " + pages, x + 246, y + 9, 0xFFFFFFFF);
        button(ctx, x + 268, y + 5, 20, ">", false);

        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < ids.size(); i++) {
            String id = ids.get(page * PER_PAGE + i);
            int cx = x + 10 + i % 6 * 46;
            int cy = y + 24 + i / 6 * 62;
            Ui.round(ctx, cx, cy, 43, 59, 7, id.equals(Skins.selected) ? Config.accent() : 0xFF1A1826);
            Identifier texture = Skins.texture(id);
            if (texture != null) doll(ctx, texture, cx + 13, cy + 3);
            String title = Skins.title(id);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx + 21.5f, cy + 49f, 0f);
            ctx.getMatrices().scale(0.75f, 0.75f, 1f);
            Ui.center(ctx, texture == null ? "не 64x64" : Ui.trim(title, 56), 0, 0, 0xFFFFFFFF);
            ctx.getMatrices().pop();
        }

        // большой предпросмотр справа
        Ui.round(ctx, x + 290, y + 24, 100, 148, 8, 0xFF07060B);
        SkinModel.draw(ctx, Skins.current(), x + 340, y + 172, 3.6f, mouseX, mouseY);

        button(ctx, x + 290, y + 178, 100, Skins.slim ? "Руки: тонкие" : "Руки: обычные", false);
        button(ctx, x + 290, y + 198, 100, "Обычный скин", Skins.selected.isEmpty());
        button(ctx, x + 10, y + 214, 100, "Открыть папку", false);
        if (typing) Ui.round(ctx, x + 115, y + 213, 108, 18, 8, Config.accent());
        Ui.round(ctx, x + 116, y + 214, 106, 16, 7, 0xFF1D1B29);
        Ui.draw(ctx, nick.isEmpty() && !typing ? "Ник игрока..." : nick + (typing ? "_" : ""), x + 122, y + 218,
                nick.isEmpty() && !typing ? 0xFF66647A : 0xFFFFFFFF);
        button(ctx, x + 226, y + 214, 58, "Скачать", !nick.isEmpty());
        button(ctx, x + 290, y + 218, 100, "Назад", true);
    }

    /** Фигурка спереди из кусочков скина. */
    private static void doll(DrawContext ctx, Identifier t, int x, int y) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0f);
        ctx.getMatrices().scale(1.1f, 1.3f, 1f);
        part(ctx, t, 4, 0, 8, 8, 8, 8);
        part(ctx, t, 4, 0, 40, 8, 8, 8);
        part(ctx, t, 4, 8, 20, 20, 8, 12);
        part(ctx, t, 0, 8, 44, 20, 4, 12);
        part(ctx, t, 12, 8, 36, 52, 4, 12);
        part(ctx, t, 4, 20, 4, 20, 4, 12);
        part(ctx, t, 8, 20, 20, 52, 4, 12);
        ctx.getMatrices().pop();
    }

    private static void part(DrawContext ctx, Identifier t, int x, int y, int u, int v, int w, int h) {
        ctx.drawTexture(RenderLayer::getGuiTextured, t, x, y, u, v, w, h, 64, 64);
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 16, 7, active ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, text, x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left();
        int y = top();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < ids.size(); i++) {
            if (inside(mx, my, x + 10 + i % 6 * 46, y + 24 + i / 6 * 62, 43, 59)) {
                String id = ids.get(page * PER_PAGE + i);
                if (Skins.texture(id) != null) Skins.selected = id;
            }
        }
        typing = inside(mx, my, x + 116, y + 214, 106, 16);
        if (inside(mx, my, x + 226, y + 214, 58, 16)) SkinLoader.download(nick);
        if (inside(mx, my, x + 204, y + 5, 20, 16)) turn(-1);
        if (inside(mx, my, x + 268, y + 5, 20, 16)) turn(1);
        if (inside(mx, my, x + 290, y + 178, 100, 16)) Skins.slim = !Skins.slim;
        if (inside(mx, my, x + 290, y + 198, 100, 16)) Skins.selected = "";
        if (inside(mx, my, x + 10, y + 214, 100, 16)) {
            net.minecraft.util.Util.getOperatingSystem().open(Skins.FOLDER.toFile());
        }
        Config.save();
        if (inside(mx, my, x + 290, y + 218, 100, 16)) close();
        return true;
    }

    private void turn(int step) {
        ids = Skins.ids();
        int pages = Math.max(1, (ids.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(pages - 1, page + step));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        turn(-(int) Math.signum(vertical));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (typing && nick.length() < 16 && (chr == '_' || chr < 128 && Character.isLetterOrDigit(chr))) nick += chr;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (typing) {
            if (keyCode == 259 && !nick.isEmpty()) {
                nick = nick.substring(0, nick.length() - 1);
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                SkinLoader.download(nick);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
