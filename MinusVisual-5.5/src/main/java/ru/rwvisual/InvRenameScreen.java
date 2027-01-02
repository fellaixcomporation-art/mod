package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;

/** Новое название для набора вещей. */
public class InvRenameScreen extends Screen {
    private final InvManager.Kit kit;
    private TextFieldWidget field;

    public InvRenameScreen(InvManager.Kit kit) {
        super(Ui.text("Название набора"));
        this.kit = kit;
    }

    @Override
    protected void init() {
        field = new TextFieldWidget(textRenderer, width / 2 - 80, height / 2 - 10, 160, 20, Ui.text("Название набора"));
        field.setMaxLength(20);
        field.setText(kit.name);
        addDrawableChild(field);
        setInitialFocus(field);
        addDrawableChild(ButtonWidget.builder(Ui.text("Сохранить"), button -> {
            InvManager.rename(kit, field.getText());
            close();
        }).dimensions(width / 2 - 80, height / 2 + 16, 160, 20).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            InvManager.rename(kit, field.getText());
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Ui.center(context, "Название набора", width / 2, height / 2 - 28, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(new InventoryScreen(client.player));
    }
}
