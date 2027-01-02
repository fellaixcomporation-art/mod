package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Магазин клиента. Пока один раздел - косметика, всё бесплатно. */
public class ShopScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static final int PER_PAGE = 9;

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private Cosmetics.Slot filter;
    private int page;
    private boolean charms;

    public ShopScreen(Screen parent) {
        super(Text.literal("MinusVisual"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Backdrop.render(ctx, width, height);
    }

    private List<Cosmetics.Item> visible() {
        return Cosmetics.ALL.stream().filter(item -> filter == null || item.slot == filter).toList();
    }

    private int pages() {
        return Math.max(1, (visible().size() + PER_PAGE - 1) / PER_PAGE);
    }

    private void chip(DrawContext ctx, int x, int y, int w, int h, String text, boolean active, int mx, int my,
                      Runnable action) {
        Hit hit = new Hit(x, y, w, h, action);
        Ui.round(ctx, x, y, w, h, 6, active ? Config.accent() : hit.has(mx, my) ? 0xFF3A3650 : 0xF0232033);
        Snow.cap(ctx, x, y, w);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(hit);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        hits.clear();
        int panelW = Math.min(width - 12, 420);
        int panelH = Math.min(height - 12, 250);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        Ui.round(ctx, left, top, panelW, panelH, 12, 0xF0100F18);

        Ui.draw(ctx, "Магазин", left + 10, top + 9, Config.accent());
        chip(ctx, left + 70, top + 5, 76, 16, "Косметика", !charms, mouseX, mouseY, () -> section(false));
        chip(ctx, left + 150, top + 5, 66, 16, "Брелки", charms, mouseX, mouseY, () -> section(true));
        chip(ctx, left + panelW - 60, top + 5, 52, 16, "Назад", false, mouseX, mouseY, this::close);

        if (charms) {
            charms(ctx, left, top, panelW, panelH, mouseX, mouseY);
            Snow.fall(ctx, width, height, 60);
            return;
        }

        int tabW = (panelW - 16 - 5 * 3) / 6;
        chip(ctx, left + 8, top + 26, tabW, 15, "Все", filter == null, mouseX, mouseY, () -> pick(null));
        Cosmetics.Slot[] slots = Cosmetics.Slot.values();
        for (int i = 0; i < slots.length; i++) {
            Cosmetics.Slot slot = slots[i];
            chip(ctx, left + 8 + (i + 1) * (tabW + 3), top + 26, tabW, 15, slot.title, filter == slot, mouseX, mouseY,
                    () -> pick(slot));
        }

        // слева вы в надетых вещах, фигурка медленно поворачивается
        int previewW = 110;
        int bodyTop = top + 46;
        int bodyH = panelH - 70;
        Ui.round(ctx, left + 8, bodyTop, previewW, bodyH, 8, 0xFF1A1826);
        List<Cosmetics.Item> worn = Cosmetics.EQUIPPED.stream().map(Cosmetics::byId).filter(item -> item != null).toList();
        float scale = Math.min(3.2f, bodyH / 52f);
        CosmeticPreview.draw(ctx, worn, left + 8 + previewW / 2f, bodyTop + bodyH / 2f, 22f, scale,
                System.currentTimeMillis() % 12000 / 12000f * (float) Math.PI * 2f);

        List<Cosmetics.Item> list = visible();
        page = Math.min(page, pages() - 1);
        int gridX = left + 8 + previewW + 6;
        int cardW = (left + panelW - 8 - gridX - 8) / 3;
        int cardH = (bodyH - 8) / 3;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < list.size(); i++) {
            Cosmetics.Item item = list.get(page * PER_PAGE + i);
            int x = gridX + i % 3 * (cardW + 4);
            int y = bodyTop + i / 3 * (cardH + 4);
            boolean on = Cosmetics.EQUIPPED.contains(item.id);
            Hit hit = new Hit(x, y, cardW, cardH, () -> Cosmetics.toggle(item));
            Ui.round(ctx, x, y, cardW, cardH, 8, on ? Config.accent() : hit.has(mouseX, mouseY) ? 0xFF3A3650 : 0xFF232033);
            Ui.round(ctx, x + 1, y + 1, cardW - 2, cardH - 2, 7, 0xFF1A1826);
            float centerY = switch (item.slot) {
                case HEAD, FACE -> 31f;
                case BACK -> 19f;
                case SHOULDER -> 25f;
                case AROUND -> 23f;
            };
            float area = switch (item.slot) {
                case HEAD, FACE -> 20f;
                case BACK -> 30f;
                case SHOULDER -> 20f;
                case AROUND -> 46f;
            };
            float angle = item.slot == Cosmetics.Slot.BACK ? 2.6f : 0.5f;
            ctx.enableScissor(x + 2, y + 2, x + cardW - 2, y + cardH - 11);
            CosmeticPreview.draw(ctx, List.of(item), x + cardW / 2f, y + (cardH - 10) / 2f, centerY,
                    (cardH - 12) / area, angle);
            ctx.disableScissor();
            Ui.center(ctx, Ui.trim(item.name, cardW - 4), x + cardW / 2, y + cardH - 10,
                    on ? Config.accent() : 0xFFFFFFFF);
            hits.add(hit);
        }

        int bottom = top + panelH - 20;
        chip(ctx, gridX, bottom, 24, 15, "<", false, mouseX, mouseY, () -> page = Math.floorMod(page - 1, pages()));
        chip(ctx, left + panelW - 32, bottom, 24, 15, ">", false, mouseX, mouseY, () -> page = (page + 1) % pages());
        Ui.center(ctx, "Страница " + (page + 1) + " из " + pages(), (gridX + left + panelW - 8) / 2, bottom + 4, 0xFF9C9AAE);
        chip(ctx, left + 8, bottom, previewW, 15, "Снять всё", false, mouseX, mouseY, () -> {
            Cosmetics.EQUIPPED.clear();
            Config.save();
        });
        Snow.fall(ctx, width, height, 60);
    }

    private void section(boolean value) {
        charms = value;
        page = 0;
    }

    private int charmPages() {
        return (Charms.ALL.length + PER_PAGE - 1) / PER_PAGE;
    }

    private static final String[] SWORD = {"..........CCC", ".........CWCC", "........CWCC.", ".......CWCC..",
            "......CWCC...", ".K...CWCC....", ".KK.CWCC.....", "..KKWCC......", "...KKC.......", "..BBKK.......",
            ".BB..KK......", "BB...........", "B............"};

    /** Раздел брелков: слева меч с брелком, справа карточки. */
    private void charms(DrawContext ctx, int left, int top, int panelW, int panelH, int mouseX, int mouseY) {
        Ui.draw(ctx, "Вешаются на рукоять меча и инструментов", left + 10, top + 30, 0xFF9C9AAE);
        int previewW = 110;
        int bodyTop = top + 46;
        int bodyH = panelH - 70;
        Ui.round(ctx, left + 8, bodyTop, previewW, bodyH, 8, 0xFF1A1826);
        float pixel = 6f;
        float swordX = left + 8 + (previewW - 13 * pixel) / 2f;
        float swordY = bodyTop + 12;
        for (int row = 0; row < SWORD.length; row++) {
            for (int col = 0; col < SWORD[row].length(); col++) {
                int rgb = switch (SWORD[row].charAt(col)) {
                    case 'C' -> 0xFF4FE3F0;
                    case 'W' -> 0xFFD9FCFF;
                    case 'K' -> 0xFF1F5F73;
                    case 'B' -> 0xFF8A5A2B;
                    default -> 0;
                };
                if (rgb != 0) Ui.round(ctx, swordX + col * pixel, swordY + row * pixel, pixel, pixel, 0, rgb);
            }
        }
        float swing = 0.25f * (float) Math.sin(System.currentTimeMillis() / 500.0);
        if (Charms.current() != null) {
            Charms.icon(ctx, Charms.current(), swordX + pixel, swordY + 12 * pixel,
                    Math.min(5f, (bodyTop + bodyH - swordY - 12 * pixel - 4) / 12f) * Math.min(1.2f, Charms.size), swing);
        }

        page = Math.min(page, charmPages() - 1);
        int gridX = left + 8 + previewW + 6;
        int cardW = (left + panelW - 8 - gridX - 8) / 3;
        int cardH = (bodyH - 8) / 3;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < Charms.ALL.length; i++) {
            Charms.Charm charm = Charms.ALL[page * PER_PAGE + i];
            int x = gridX + i % 3 * (cardW + 4);
            int y = bodyTop + i / 3 * (cardH + 4);
            boolean on = charm.id().equals(Charms.selected);
            Hit hit = new Hit(x, y, cardW, cardH, () -> {
                Charms.selected = on ? "" : charm.id();
                Config.save();
            });
            Ui.round(ctx, x, y, cardW, cardH, 8, on ? Config.accent() : hit.has(mouseX, mouseY) ? 0xFF3A3650 : 0xFF232033);
            Ui.round(ctx, x + 1, y + 1, cardW - 2, cardH - 2, 7, 0xFF1A1826);
            Charms.icon(ctx, charm, x + cardW / 2f, y + 3, Math.max(1f, (cardH - 15) / 11f), 0f);
            Ui.center(ctx, Ui.trim(charm.name(), cardW - 4), x + cardW / 2, y + cardH - 10,
                    on ? Config.accent() : 0xFFFFFFFF);
            hits.add(hit);
        }

        int bottom = top + panelH - 20;
        chip(ctx, gridX, bottom, 24, 15, "<", false, mouseX, mouseY,
                () -> page = Math.floorMod(page - 1, charmPages()));
        chip(ctx, left + panelW - 32, bottom, 24, 15, ">", false, mouseX, mouseY,
                () -> page = (page + 1) % charmPages());
        Ui.center(ctx, "Страница " + (page + 1) + " из " + charmPages(), (gridX + left + panelW - 8) / 2,
                bottom + 4, 0xFF9C9AAE);
        chip(ctx, left + 8, bottom, 50, 15, "Снять", false, mouseX, mouseY, () -> {
            Charms.selected = "";
            Config.save();
        });
        chip(ctx, left + 61, bottom, 27, 15, "-", false, mouseX, mouseY, () -> resize(-0.2f));
        chip(ctx, left + 91, bottom, 27, 15, "+", false, mouseX, mouseY, () -> resize(0.2f));
    }

    private void resize(float step) {
        Charms.size = Math.max(0.6f, Math.min(2f, Charms.size + step));
        Config.save();
    }

    private void pick(Cosmetics.Slot slot) {
        filter = slot;
        page = 0;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Hit hit : hits) {
            if (button == 0 && hit.has(mx, my)) {
                hit.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        page = Math.floorMod(page + (vertical > 0 ? -1 : 1), charms ? charmPages() : pages());
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
