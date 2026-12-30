package ru.rwvisual.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int rwvisual$x();

    @Accessor("y")
    int rwvisual$y();

    @Accessor("focusedSlot")
    Slot rwvisual$focusedSlot();
}
