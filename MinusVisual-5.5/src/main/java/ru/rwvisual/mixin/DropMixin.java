package ru.rwvisual.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Module;

/** Не даёт случайно выбросить инструмент, броню или тотем клавишей Q. */
@Mixin(ClientPlayerEntity.class)
public class DropMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void rwvisual$lock(CallbackInfoReturnable<Boolean> cir) {
        if (!Module.DROP_LOCK.enabled) return;
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        ItemStack held = player.getMainHandStack();
        boolean slot = (Module.DROP_LOCK.slots & 1 << player.getInventory().selectedSlot) != 0;
        boolean item = Module.DROP_LOCK.option == 0 && (held.isDamageable() || held.isOf(Items.TOTEM_OF_UNDYING));
        if (slot || item) {
            if (!held.isEmpty()) player.sendMessage(Text.literal(ru.rwvisual.Lang.t("§cВыброс заблокирован")), true);
            cir.setReturnValue(false);
        }
    }
}
