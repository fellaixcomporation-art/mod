package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Меню: вкладки, поиск, карточки с переключателями. */
public class MenuScreen extends Screen {
    private static final int W = 360;
    private static final int H = 208;
    private static final int CARD_W = 168;
    private static final int CARD_H = 30;

    private static Module.Category tab = Module.Category.HUD;
    private String search = "";
    private int scroll;
    private final long opened = System.currentTimeMillis();
    private long tabChanged = System.currentTimeMillis();
    private long lastFrame = System.nanoTime();
    private float scrollShown;
    private float lineX = -1;
    private float lineW;
    private final float[] toggle = new float[Module.values().length];
    private final float[] hovered = new float[Module.values().length];

    public MenuScreen() {
        super(Text.literal("RW Visual"));
        for (Module m : Module.values()) toggle[m.ordinal()] = m.enabled ? 1f : 0f;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private List<Module> visible() {
        List<Module> list = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT);
        for (Module m : Module.values()) {
            boolean match = query.isEmpty() ? m.category == tab : m.title.toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(m);
        }
        return list;
    }

    private int maxScroll() {
        int rows = (visible().size() + 1) / 2;
        return Math.max(0, rows * (CARD_H + 5) - (H - 40));
    }

    private int cardX(int i) {
        return left() + 8 + (i % 2) * (CARD_W + 8);
    }

    private int cardY(int i) {
        return top() + 34 + (i / 2) * (CARD_H + 5) - Math.round(scrollShown);
    }

    private static void round(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int cut = r - (int) Math.round(Math.sqrt(r * r - d * d));
            ctx.fill(x + cut, y + i, x + w - cut, y + i + 1, color);
            ctx.fill(x + cut, y + h - i - 1, x + w - cut, y + h - i, color);
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float t = Anim.easeOut((System.currentTimeMillis() - opened) / 250f);
        ctx.fill(0, 0, width, height, (int) (0x90 * t) << 24);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        scrollShown = Anim.approach(scrollShown, scroll, 16f, dt);
        float slide = 1f - Anim.easeOut((System.currentTimeMillis() - opened) / 250f);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, slide * 30f, 0f);
        int x = left();
        int y = top();
        ctx.drawCenteredTextWithShadow(textRenderer, "✦ RW Visual", width / 2, y - 13, 0xFFFFFFFF);
        round(ctx, x, y, W, H, 8, 0xF0111019);

        int tx = x + 10;
        for (Module.Category category : Module.Category.values()) {
            int tw = textRenderer.getWidth(category.title);
            boolean active = search.isEmpty() && category == tab;
            ctx.drawTextWithShadow(textRenderer, category.title, tx, y + 11, active ? 0xFFFFFFFF : 0xFF77758A);
            if (active) {
                if (lineX < 0) {
                    lineX = tx;
                    lineW = tw;
                }
                lineX = Anim.approach(lineX, tx, 16f, dt);
                lineW = Anim.approach(lineW, tw, 16f, dt);
                ctx.fill((int) lineX, y + 23, (int) (lineX + lineW), y + 25, Config.accent());
            }
            tx += tw + 16;
        }
        round(ctx, x + W - 118, y + 6, 110, 18, 5, 0xFF1C1A28);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Поиск..." : textRenderer.trimToWidth(search, 94) + "_",
                x + W - 111, y + 11, search.isEmpty() ? 0xFF66647A : 0xFFFFFFFF);

        ctx.enableScissor(x, y + 32, x + W, y + H - 6);
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = cardX(i);
            int cy = cardY(i);
            boolean hover = inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H);
            int id = m.ordinal();
            hovered[id] = Anim.approach(hovered[id], hover ? 1f : 0f, 14f, dt);
            toggle[id] = Anim.approach(toggle[id], m.enabled ? 1f : 0f, 14f, dt);
            float enter = Anim.easeOut((System.currentTimeMillis() - tabChanged - i * 20L) / 220f);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0f, (1f - enter) * 14f, 0f);
            round(ctx, cx, cy, CARD_W, CARD_H, 6, Anim.mix(0xFF1A1826, 0xFF2A263B, hovered[id]));
            boolean hasOptions = m.options.length > 0;
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.title, CARD_W - 50),
                    cx + 7, cy + (hasOptions ? 5 : 11), m.enabled ? 0xFFFFFFFF : 0xFF9C9AAE);
            if (hasOptions) {
                ctx.drawTextWithShadow(textRenderer, "‹ " + m.options[m.option] + " ›", cx + 7, cy + 18, Config.accent());
            }
            ctx.drawTextWithShadow(textRenderer, "⚙", cx + CARD_W - 40, cy + 11, hover ? 0xFFFFFFFF : 0xFF66647A);
            int sx = cx + CARD_W - 27;
            round(ctx, sx, cy + 9, 20, 11, 5, Anim.mix(0xFF35324A, Config.accent(), toggle[id]));
            round(ctx, sx + 1 + Math.round(9 * toggle[id]), cy + 10, 9, 9, 4, 0xFFFFFFFF);
            ctx.getMatrices().pop();
        }
        ctx.disableScissor();

        int dx = width / 2 - Config.COLORS.length * 9;
        round(ctx, dx - 6, y + H + 6, Config.COLORS.length * 18 + 8, 20, 8, 0xF0111019);
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (i == Config.color) round(ctx, dx + i * 18 - 2, y + H + 8, 16, 16, 7, 0xFFFFFFFF);
            round(ctx, dx + i * 18, y + H + 10, 12, 12, 5, Config.COLORS[i]);
        }
        ctx.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left();
        int y = top();
        int tx = x + 10;
        for (Module.Category category : Module.Category.values()) {
            int tw = textRenderer.getWidth(category.title);
            if (inside(mouseX, mouseY, tx - 4, y + 4, tw + 8, 24)) {
                tab = category;
                tabChanged = System.currentTimeMillis();
                scrollShown = 0;
                search = "";
                scroll = 0;
                return true;
            }
            tx += tw + 16;
        }
        if (mouseY >= y + 32 && mouseY < y + H - 6) {
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int cx = cardX(i);
                int cy = cardY(i);
                if (!inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H)) continue;
                if (button == 1 || (mouseX >= cx + CARD_W - 44 && mouseX < cx + CARD_W - 29)) {
                    client.setScreen(new SettingsScreen(m, this));
                    return true;
                }
                boolean onOption = m.options.length > 0 && mouseY >= cy + 15 && mouseX < cx + CARD_W - 46;
                if (onOption) {
                    m.option = (m.option + 1) % m.options.length;
                    if (m == Module.HIT_SOUND && client.player != null) Effects.playHitSound(client.player);
                } else {
                    m.enabled = !m.enabled;
                    Hud.notify(m);
                }
                Config.save();
                return true;
            }
        }
        int dx = width / 2 - Config.COLORS.length * 9;
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (inside(mouseX, mouseY, dx + i * 18 - 2, y + H + 8, 16, 16)) {
                Config.color = i;
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (vertical * 18)));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (chr >= ' ' && search.length() < 24) {
            search += chr;
            scroll = 0;
        }
        return true;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (RwVisual.menuKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        if (keyCode == 259 && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
