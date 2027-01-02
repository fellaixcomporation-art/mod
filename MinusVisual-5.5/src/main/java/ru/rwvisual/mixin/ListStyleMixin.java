package ru.rwvisual.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Config;
import ru.rwvisual.MenuStyle;
import ru.rwvisual.Ui;

@Mixin(EntryListWidget.class)
public class ListStyleMixin {
    @Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true)
    private void rwvisual$panel(DrawContext context, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        ClickableWidget list = (ClickableWidget) (Object) this;
        int width = Math.min(list.getWidth() - 12, 340);
        Ui.round(context, list.getX() + (list.getWidth() - width) / 2f, list.getY() + 2, width,
                list.getHeight() - 4, 12, 0xB0100F18);
        ci.cancel();
    }

    @Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true)
    private void rwvisual$noLines(DrawContext context, CallbackInfo ci) {
        if (MenuStyle.active()) ci.cancel();
    }

    @Inject(method = "drawSelectionHighlight", at = @At("HEAD"), cancellable = true)
    private void rwvisual$selection(DrawContext context, int y, int entryWidth, int entryHeight, int borderColor,
                                    int fillColor, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        ClickableWidget list = (ClickableWidget) (Object) this;
        float x = list.getX() + (list.getWidth() - entryWidth) / 2f;
        Ui.round(context, x, y - 2, entryWidth, entryHeight + 4, 8, Config.accent());
        Ui.round(context, x + 1, y - 1, entryWidth - 2, entryHeight + 2, 7, 0xF0181524);
        Ui.round(context, x + 1, y - 1, entryWidth - 2, entryHeight + 2, 7, Config.alpha(Config.accent(), 0.2f));
        ci.cancel();
    }
}
