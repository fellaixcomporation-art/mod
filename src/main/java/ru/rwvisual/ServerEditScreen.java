package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;

/** Добавление, изменение сервера и подключение по адресу. */
public class ServerEditScreen extends Screen {
    private final ServerScreen parent;
    private final ServerList servers;
    private final ServerInfo editing;
    private final boolean direct;
    private TextFieldWidget name;
    private TextFieldWidget address;
    private String problem = "";

    public ServerEditScreen(ServerScreen parent, ServerList servers, ServerInfo editing, boolean direct) {
        super(Ui.text("Сервер"));
        this.parent = parent;
        this.servers = servers;
        this.editing = editing;
        this.direct = direct;
    }

    @Override
    protected void init() {
        String oldName = name != null ? name.getText() : editing != null ? editing.name : "";
        String oldAddress = address != null ? address.getText() : editing != null ? editing.address : "";
        name = new TextFieldWidget(textRenderer, width / 2 - 100, height / 2 - 34, 200, 20, Ui.text("Название"));
        name.setMaxLength(64);
        name.setText(oldName);
        name.visible = !direct;
        address = new TextFieldWidget(textRenderer, width / 2 - 100, height / 2 + 4, 200, 20, Ui.text("Адрес"));
        address.setMaxLength(128);
        address.setText(oldAddress);
        addDrawableChild(name);
        addDrawableChild(address);
        setInitialFocus(direct ? address : name);
        addDrawableChild(ButtonWidget.builder(Ui.text(direct ? "Подключиться" : "Сохранить"), button -> done())
                .dimensions(width / 2 - 100, height / 2 + 34, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Ui.text("Отмена"), button -> close())
                .dimensions(width / 2 + 2, height / 2 + 34, 98, 20).build());
    }

    private void done() {
        String where = address.getText().trim();
        if (where.isEmpty() || !ServerAddress.isValid(where)) {
            problem = "Неверный адрес";
            return;
        }
        String title = name.getText().trim().isEmpty() ? where : name.getText().trim();
        if (direct) {
            ServerScreen.connect(parent, new ServerInfo(where, where, ServerInfo.ServerType.OTHER));
            return;
        }
        if (editing == null) {
            servers.add(new ServerInfo(title, where, ServerInfo.ServerType.OTHER), false);
        } else {
            editing.name = title;
            editing.address = where;
        }
        servers.saveFile();
        client.setScreen(new ServerScreen(new MainMenuScreen()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            done();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        Backdrop.render(context, width, height);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (!direct) Ui.center(context, "Название", width / 2, height / 2 - 46, 0xFFFFFFFF);
        Ui.center(context, "Адрес", width / 2, height / 2 - 8, 0xFFFFFFFF);
        Ui.center(context, problem, width / 2, height / 2 + 60, 0xFFFF8888);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
