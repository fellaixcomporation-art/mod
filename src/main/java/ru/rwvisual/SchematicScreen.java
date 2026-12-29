package ru.rwvisual;

import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Список схем, рисунок постройки и управление голограммой. */
public class SchematicScreen extends Screen {
    private static final int W = 420;
    private static final int H = 236;
    private static final int ROWS = 12;

    private final Screen parent;
    private List<String> ids = Schematics.ids();
    private String selected = Schematics.placed.isEmpty() ? "brewer" : Schematics.placed;
    private int page;
    private boolean layers;
    private int view;
    private int slice;

    public SchematicScreen(Screen parent) {
        super(Text.literal("Схемы"));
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
        ctx.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 13, Config.alpha(Config.accent(), 0.4f));
        Ui.round(ctx, x, y, W, H, 12, 0xF8100F18);
        Ui.draw(ctx, "Схемы", x + 12, y + 8, 0xFFFFFFFF);
        button(ctx, x + W - 70, y + 5, 62, "← Меню", false);

        for (int i = 0; i < ROWS && page * ROWS + i < ids.size(); i++) {
            String id = ids.get(page * ROWS + i);
            int ry = y + 24 + i * 13;
            Ui.round(ctx, x + 8, ry, 122, 12, 5, id.equals(selected) ? Config.accent() : 0xFF1A1826);
            Ui.draw(ctx, Ui.trim(Schematics.get(id).title(), 114), x + 12, ry + 2, 0xFFFFFFFF);
        }

        Schematics.Schematic s = Schematics.get(selected);
        Ui.round(ctx, x + 136, y + 24, 276, 128, 8, 0xFF07060B);
        slice = Math.max(0, Math.min(slice, s.sy() - 1));
        if (!s.cells().isEmpty()) {
            if (layers) flat(ctx, s, x + 136, y + 24, 276, 128);
            else cubes(ctx, s, x + 136, y + 24, 276, 128);
        }
        Ui.draw(ctx, s.sx() + "x" + s.sy() + "x" + s.sz(), x + 142, y + 28, 0xFF9C9AAE);

        materials(ctx, s, x + 136, y + 156);
        Ui.draw(ctx, Ui.trim(s.info(), W - 16), x + 8, y + 182, 0xFF9C9AAE);

        button(ctx, x + 8, y + 196, 60, layers ? "3D" : "Слои", false);
        button(ctx, x + 72, y + 196, 58, "Повернуть", false);
        if (layers) {
            button(ctx, x + 136, y + 196, 20, "-", false);
            Ui.center(ctx, (slice + 1) + " / " + s.sy(), x + 180, y + 200, 0xFFFFFFFF);
            button(ctx, x + 204, y + 196, 20, "+", false);
        }
        button(ctx, x + 240, y + 196, 84, "Поставить", true);
        button(ctx, x + 328, y + 196, 84, "Убрать", false);

        button(ctx, x + 8, y + 215, 122, "Открыть папку", false);
        if (!Schematics.placed.isEmpty()) {
            String[] moves = {"X-", "X+", "Y-", "Y+", "Z-", "Z+"};
            for (int i = 0; i < 6; i++) button(ctx, x + 136 + i * 30, y + 215, 28, moves[i], false);
            String layer = Schematics.layer < 0 ? "все" : String.valueOf(Schematics.layer + 1);
            button(ctx, x + 320, y + 215, 20, "<", false);
            Ui.center(ctx, "Слой: " + layer, x + 366, y + 219, 0xFFFFFFFF);
            button(ctx, x + 392, y + 215, 20, ">", false);
        }
    }

    /** Объёмный рисунок: у каждого куба видны крышка и две стенки. */
    private void cubes(DrawContext ctx, Schematics.Schematic s, int px, int py, int pw, int ph) {
        List<Schematics.Cell> list = new ArrayList<>();
        int wide = view % 2 == 0 ? s.sx() : s.sz();
        int deep = view % 2 == 0 ? s.sz() : s.sx();
        for (Schematics.Cell c : s.cells()) {
            int x = c.x();
            int z = c.z();
            int nx = view == 1 ? s.sz() - 1 - z : view == 2 ? s.sx() - 1 - x : view == 3 ? z : x;
            int nz = view == 1 ? x : view == 2 ? s.sz() - 1 - z : view == 3 ? s.sx() - 1 - x : z;
            list.add(new Schematics.Cell(nx, c.y(), nz, c.state()));
        }
        list.sort(Comparator.comparingInt((Schematics.Cell c) -> c.x() + c.y() + c.z()));
        float a = Math.min((pw - 16f) / (wide + deep), (ph - 16f) / ((wide + deep) / 2f + s.sy()));
        a = Math.min(a, 16f);
        float ox = px + pw / 2f - (wide - deep) * a / 2f;
        float oy = py + ph / 2f - ((wide + deep) * a / 2f + s.sy() * a) / 2f + s.sy() * a;
        for (Schematics.Cell c : list) {
            int color = Schematics.color(c.state());
            float sx = ox + (c.x() - c.z()) * a;
            float sy = oy + (c.x() + c.z()) * a / 2f - (c.y() + 1) * a;
            face(ctx, sx, sy, a, a / 2, -a, a / 2, shade(color, 1.1f));
            face(ctx, sx - a, sy + a / 2, a, a / 2, 0, a, shade(color, 0.8f));
            face(ctx, sx, sy + a, a, -a / 2, 0, a, shade(color, 0.6f));
        }
    }

    private static int shade(int color, float k) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * k));
        int g = Math.min(255, (int) (((color >> 8) & 255) * k));
        int b = Math.min(255, (int) ((color & 255) * k));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Параллелограмм: растягиваем квадрат 1x1 по двум сторонам. */
    private static void face(DrawContext ctx, float x, float y, float ax, float ay, float bx, float by, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().multiplyPositionMatrix(new Matrix4f().m00(ax).m01(ay).m10(bx).m11(by).m30(x).m31(y));
        ctx.fill(0, 0, 1, 1, color);
        ctx.getMatrices().pop();
    }

    /** Вид сверху на один слой со значками блоков. */
    private void flat(DrawContext ctx, Schematics.Schematic s, int px, int py, int pw, int ph) {
        float cell = Math.min(16f, Math.min((pw - 40f) / s.sx(), (ph - 8f) / s.sz()));
        float ox = px + (pw - cell * s.sx()) / 2f;
        float oy = py + (ph - cell * s.sz()) / 2f;
        for (Schematics.Cell c : s.cells()) {
            if (c.y() != slice) continue;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(ox + c.x() * cell, oy + c.z() * cell, 0f);
            ctx.getMatrices().scale(cell / 16f, cell / 16f, 1f);
            ctx.fill(0, 0, 16, 16, 0x60000000 | Schematics.color(c.state()));
            ctx.drawItem(new ItemStack(item(c)), 0, 0);
            ctx.getMatrices().pop();
        }
    }

    private static Item item(Schematics.Cell c) {
        if (c.state().isOf(Blocks.WATER)) return Items.WATER_BUCKET;
        if (c.state().isOf(Blocks.LAVA)) return Items.LAVA_BUCKET;
        return c.state().getBlock().asItem();
    }

    /** Сколько чего нужно собрать. */
    private void materials(DrawContext ctx, Schematics.Schematic s, int x, int y) {
        Map<Item, Integer> count = new LinkedHashMap<>();
        for (Schematics.Cell c : s.cells()) count.merge(item(c), 1, Integer::sum);
        count.remove(Items.AIR);
        List<Map.Entry<Item, Integer>> list = new ArrayList<>(count.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        for (int i = 0; i < Math.min(9, list.size()); i++) {
            int ix = x + i * 31;
            ctx.drawItem(new ItemStack(list.get(i).getKey()), ix, y);
            Ui.draw(ctx, "x" + list.get(i).getValue(), ix + 2, y + 16, 0xFFFFFFFF);
        }
    }

    private void button(DrawContext ctx, int x, int y, int w, String text, boolean active) {
        Ui.round(ctx, x, y, w, 16, 7, active ? Config.accent() : 0xFF302C47);
        Ui.center(ctx, Ui.trim(text, w - 4), x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left();
        int y = top();
        if (inside(mx, my, x + W - 70, y + 5, 62, 16)) close();
        for (int i = 0; i < ROWS && page * ROWS + i < ids.size(); i++) {
            if (inside(mx, my, x + 8, y + 24 + i * 13, 122, 12)) {
                selected = ids.get(page * ROWS + i);
                slice = 0;
            }
        }
        if (inside(mx, my, x + 8, y + 196, 60, 16)) layers = !layers;
        if (inside(mx, my, x + 72, y + 196, 58, 16)) {
            view = (view + 1) % 4;
            Schematics.rotation = view;
            Config.save();
        }
        if (layers && inside(mx, my, x + 136, y + 196, 20, 16)) slice--;
        if (layers && inside(mx, my, x + 204, y + 196, 20, 16)) slice++;
        if (inside(mx, my, x + 240, y + 196, 84, 16)) {
            Schematics.place(client, selected);
            client.setScreen(null);
            return true;
        }
        if (inside(mx, my, x + 328, y + 196, 84, 16)) {
            Schematics.placed = "";
            Config.save();
        }
        if (inside(mx, my, x + 8, y + 215, 122, 16)) {
            net.minecraft.util.Util.getOperatingSystem().open(Schematics.FOLDER.toFile());
        }
        if (!Schematics.placed.isEmpty()) {
            for (int i = 0; i < 6; i++) {
                if (!inside(mx, my, x + 136 + i * 30, y + 215, 28, 16)) continue;
                int step = i % 2 == 0 ? -1 : 1;
                Schematics.origin = Schematics.origin.add(i < 2 ? step : 0, i == 2 || i == 3 ? step : 0,
                        i > 3 ? step : 0);
                Config.save();
            }
            int height = Schematics.get(Schematics.placed).sy();
            if (inside(mx, my, x + 320, y + 215, 20, 16)) Schematics.layer = Math.max(-1, Schematics.layer - 1);
            if (inside(mx, my, x + 392, y + 215, 20, 16)) {
                Schematics.layer = Math.min(height - 1, Schematics.layer + 1);
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int pages = Math.max(1, (ids.size() + ROWS - 1) / ROWS);
        page = Math.max(0, Math.min(pages - 1, page - (int) Math.signum(vertical)));
        ids = Schematics.ids();
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
