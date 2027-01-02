package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Свой выбор сервера: крутящаяся лента серверов, сведения слева, большие кнопки справа. */
public class ServerScreen extends Screen {
    /** Обычный игровой список, открытый по кнопке: его не подменяем. */
    public static Screen classic;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record Icon(int hash, Identifier id, int width, int height) {}

    private static final Map<String, Icon> ICONS = new HashMap<>();
    private static final int CARD = 76;

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
    private ServerList servers;
    private int selected;
    private int deleting = -1;
    private float offset;
    private float target;
    private float pause;
    private boolean dragging;
    private long lastFrame = System.nanoTime();

    public ServerScreen(Screen parent) {
        super(Text.literal("MinusVisual"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (servers != null) return;
        servers = new ServerList(client);
        servers.loadFile();
        ping();
    }

    private void ping() {
        for (int i = 0; i < servers.size(); i++) {
            ServerInfo info = servers.get(i);
            info.ping = -1L;
            info.label = Text.empty();
            info.playerCountLabel = Text.empty();
            MultiplayerServerListPinger current = pinger;
            ServerList list = servers;
            MinecraftClient game = client;
            Util.getIoWorkerExecutor().execute(() -> {
                try {
                    current.add(info, () -> game.execute(list::saveFile), () -> { });
                } catch (Exception e) {
                    info.label = Ui.text("Сервер не найден");
                }
            });
        }
    }

    @Override
    public void tick() {
        pinger.tick();
    }

    @Override
    public void removed() {
        pinger.cancel();
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Backdrop.render(ctx, width, height);
    }

    /** Лента замыкается в кольцо, когда серверов достаточно. */
    private boolean ring() {
        return servers.size() >= 4;
    }

    private float distance(int index) {
        int n = servers.size();
        if (!ring()) return index - (n - 1) / 2f;
        float d = ((index - offset) % n + n) % n;
        return d > n / 2f ? d - n : d;
    }

    private void select(int index) {
        selected = index;
        deleting = -1;
        pause = 6f;
        if (ring()) target = offset + distance(index);
    }

    private void step(int direction) {
        if (servers.size() > 0) select(Math.floorMod(selected + direction, servers.size()));
    }

    private void slide(double mouseX) {
        if (!ring()) return;
        float part = (float) Math.max(0, Math.min(1, (mouseX - (width / 2.0 - 90)) / 180.0));
        target = part * (servers.size() - 1);
        pause = 6f;
    }

    private void button(DrawContext ctx, int x, int y, int w, int h, String text, float scale, int color,
                        int mx, int my, Runnable action) {
        Hit hit = new Hit(x, y, w, h, action);
        boolean over = hit.has(mx, my);
        Ui.round(ctx, x, y, w, h, 9, Config.alpha(color, 0.95f));
        Ui.round(ctx, x + 1, y + 1, w - 2, h - 2, 8, Anim.mix(0xF0151320, color, over ? 0.85f : 0.22f));
        Snow.cap(ctx, x, y, w);
        String label = Ui.trim(text, (int) ((w - 8) / scale));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + w / 2f, y + h / 2f - 4 * scale, 0f);
        ctx.getMatrices().scale(scale, scale, 1f);
        Ui.center(ctx, label, 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().pop();
        hits.add(hit);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        hits.clear();
        long frame = System.nanoTime();
        float dt = Math.min(0.1f, (frame - lastFrame) / 1_000_000_000f);
        lastFrame = frame;
        double time = System.currentTimeMillis() / 1000.0 % 100000;
        int accent = Config.accent();
        int n = servers.size();
        if (selected >= n) selected = Math.max(0, n - 1);

        Ui.center(ctx, "Сетевая игра", width / 2, 8, 0xFFFFFFFF);

        pause -= dt;
        if (ring()) {
            boolean over = mouseY > 20 && mouseY < 104;
            if (pause <= 0 && !over && !dragging) target += dt * 0.12f;
            offset = Anim.approach(offset, target, 8f, dt);
        }

        // сначала дальние карточки, чтобы ближние были поверх
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (Math.abs(distance(i)) * CARD < width / 2f + CARD) order.add(i);
        }
        order.sort((a, b) -> Float.compare(Math.abs(distance(b)), Math.abs(distance(a))));
        for (int i : order) card(ctx, i, time, mouseX, mouseY);

        // ползунок
        int sx = width / 2 - 90;
        Ui.round(ctx, sx, 105, 180, 4, 2, 0xFF2A2738);
        if (n > 0) {
            float part = ring() ? (((offset % n) + n) % n) / Math.max(1, n - 1) : 0.5f;
            Ui.round(ctx, sx + Math.min(1f, part) * 160, 103, 20, 8, 4, accent);
        }
        button(ctx, sx - 20, 100, 14, 14, "<", 1f, accent, mouseX, mouseY, () -> step(-1));
        button(ctx, sx + 186, 100, 14, 14, ">", 1f, accent, mouseX, mouseY, () -> step(1));

        int top = 120;
        int bottom = height - 32;
        int rightWidth = Math.max(100, Math.min(170, width / 3));
        int infoWidth = width - rightWidth - 26;
        Ui.round(ctx, 8, top, infoWidth, bottom - top, 10, 0xD0100F18);
        if (n == 0) {
            Ui.center(ctx, "Серверов пока нет, нажмите «Добавить»", 8 + infoWidth / 2, (top + bottom) / 2 - 4, 0xFF9C9AAE);
        } else {
            info(ctx, servers.get(selected), 18, top + 8, infoWidth - 20, bottom - 4);
        }

        int rx = width - rightWidth - 8;
        int big = Math.min(44, (bottom - top - 8) / 2);
        button(ctx, rx, top, rightWidth, big, "ИГРАТЬ", 1.8f, accent, mouseX, mouseY, this::play);
        button(ctx, rx, top + big + 8, rightWidth, big, deleting == selected && n > 0 ? "ТОЧНО?" : "УДАЛИТЬ", 1.8f,
                accent, mouseX, mouseY, this::delete);

        // обычные кнопки перенесены вниз
        String[] names = {"Добавить", "Изменить", "По адресу", "Обновить", "Список", "Назад"};
        Runnable[] actions = {
                () -> client.setScreen(new ServerEditScreen(this, servers, null, false)),
                () -> {
                    if (servers.size() > 0) client.setScreen(new ServerEditScreen(this, servers, servers.get(selected), false));
                },
                () -> client.setScreen(new ServerEditScreen(this, servers, null, true)),
                () -> {
                    pinger.cancel();
                    pinger = new MultiplayerServerListPinger();
                    ping();
                },
                () -> {
                    classic = new MultiplayerScreen(parent);
                    client.setScreen(classic);
                },
                this::close};
        int bw = (width - 16 - 5 * 4) / 6;
        for (int i = 0; i < names.length; i++) {
            button(ctx, 8 + i * (bw + 4), height - 26, bw, 20, names[i], 1f, accent, mouseX, mouseY, actions[i]);
        }
    }

    private void card(DrawContext ctx, int index, double time, int mx, int my) {
        ServerInfo info = servers.get(index);
        float d = distance(index);
        float scale = 1f - Math.min(3f, Math.abs(d)) * 0.11f;
        float cx = width / 2f + d * CARD * (1f - Math.min(3f, Math.abs(d)) * 0.05f);
        float cy = 60f + (float) Math.sin(time * 1.5 + index) * 2f;
        int w = (int) (68 * scale);
        int h = (int) (68 * scale);
        int x = (int) (cx - w / 2f);
        int y = (int) (cy - h / 2f);
        boolean chosen = index == selected;
        Ui.round(ctx, x, y, w, h, 12, chosen ? Config.accent() : 0xFF35314A);
        Ui.round(ctx, x + 2, y + 2, w - 4, h - 4, 10, 0xF0151320);

        Snow.cap(ctx, x, y, w);

        // значок сам покачивается и поворачивается
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy - 6 * scale, 0f);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(time * 0.9 + index * 1.7) * 9f));
        ctx.getMatrices().scale(0.82f + 0.18f * (float) Math.abs(Math.cos(time * 0.7 + index)), 1f, 1f);
        Icon icon = icon(info);
        if (icon != null) {
            ctx.drawTexture(RenderLayer::getGuiTextured, icon.id, -20, -20, 0f, 0f, 40, 40, icon.width,
                    icon.height, icon.width, icon.height);
        } else {
            Ui.round(ctx, -20, -20, 40, 40, 10, Anim.mix(0xFF23203A, Config.accent(), 0.5f));
            String letter = info.name.isEmpty() ? "?" : info.name.substring(0, 1).toUpperCase();
            ctx.getMatrices().push();
            ctx.getMatrices().scale(2f, 2f, 1f);
            Ui.center(ctx, letter, 0, -4, 0xFFFFFFFF);
            ctx.getMatrices().pop();
        }
        ctx.getMatrices().pop();
        Ui.center(ctx, Ui.trim(info.name, w - 8), (int) cx, y + h - 12, chosen ? 0xFFFFFFFF : 0xFFAAA8BC);
        // ближние карточки добавляются позже, поэтому они проверяются первыми
        hits.add(0, new Hit(x, y, w, h, () -> select(index)));
    }

    private Icon icon(ServerInfo info) {
        byte[] bytes = info.getFavicon();
        if (bytes == null) return null;
        int hash = java.util.Arrays.hashCode(bytes);
        Icon icon = ICONS.get(info.address);
        if (icon != null && icon.hash == hash) return icon.id == null ? null : icon;
        try {
            NativeImage image = NativeImage.read(bytes);
            Identifier id = Identifier.of("rwvisual", "server/" + Integer.toHexString(info.address.hashCode()));
            client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(image));
            icon = new Icon(hash, id, image.getWidth(), image.getHeight());
        } catch (Exception e) {
            icon = new Icon(hash, null, 0, 0);
        }
        ICONS.put(info.address, icon);
        return icon.id == null ? null : icon;
    }

    private void info(DrawContext ctx, ServerInfo info, int x, int y, int w, int limit) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0f);
        ctx.getMatrices().scale(1.5f, 1.5f, 1f);
        Ui.draw(ctx, Ui.trim(info.name, (int) (w / 1.5f)), 0, 0, Config.accent());
        ctx.getMatrices().pop();
        y += 18;
        Ui.draw(ctx, Ui.trim(info.address, w), x, y, 0xFF9C9AAE);
        y += 14;
        String players = info.playerCountLabel == null ? "" : info.playerCountLabel.getString();
        String ping = info.ping < 0 ? "..." : info.ping + " мс";
        String[] lines = {"Игроки: " + (players.isEmpty() ? "..." : players),
                "Пинг: " + ping,
                "Версия: " + (info.version == null ? "..." : info.version.getString())};
        for (String line : lines) {
            if (y + 9 > limit) return;
            Ui.draw(ctx, Ui.trim(line, w), x, y, 0xFFFFFFFF);
            y += 11;
        }
        y += 4;
        if (info.label == null) return;
        // описание сервера выводим с его цветами
        for (OrderedText line : textRenderer.wrapLines(info.label, w)) {
            if (y + 9 > limit) return;
            ctx.drawText(textRenderer, line, x, y, 0xFFCCCCCC, false);
            y += 10;
        }
    }

    private void play() {
        if (servers.size() > 0) connect(this, servers.get(selected));
    }

    static void connect(Screen from, ServerInfo info) {
        MinecraftClient game = MinecraftClient.getInstance();
        ConnectScreen.connect(from, game, ServerAddress.parse(info.address), info, false, null);
    }

    private void delete() {
        if (servers.size() == 0) return;
        if (deleting != selected) {
            deleting = selected;
            return;
        }
        servers.remove(servers.get(selected));
        servers.saveFile();
        deleting = -1;
        selected = Math.max(0, selected - 1);
        offset = target = selected;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        if (my >= 100 && my < 114 && Math.abs(mx - width / 2.0) <= 90) {
            dragging = true;
            slide(mx);
            return true;
        }
        for (Hit hit : hits) {
            if (hit.has(mx, my)) {
                hit.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) slide(mx);
        return dragging;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        step(vertical > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 263) step(-1);
        else if (keyCode == 262) step(1);
        else if (keyCode == 257) play();
        else return super.keyPressed(keyCode, scanCode, modifiers);
        return true;
    }
}
