package ru.rwvisual.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rwvisual.Module;

/** Та же защита слотов, когда Q нажимают в открытом инвентаре. */
@Mixin(ClientPlayerInteractionManager.class)
public class DropSlotMixin {
    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void rwvisual$lock(int syncId, int slotId, int button, SlotActionType actionType,
                               PlayerEntity player, CallbackInfo ci) {
        if (!Module.DROP_LOCK.enabled || actionType != SlotActionType.THROW) return;
        if (slotId < 0 || slotId >= player.currentScreenHandler.slots.size()) return;
        Slot slot = player.currentScreenHandler.slots.get(slotId);
        if (slot.inventory == player.getInventory() && slot.getIndex() < 9
                && (Module.DROP_LOCK.slots & 1 << slot.getIndex()) != 0) {
            ci.cancel();
        }
    }
}
