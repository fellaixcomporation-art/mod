package ru.rwvisual.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
        ItemStack held = ((ClientPlayerEntity) (Object) this).getMainHandStack();
        if (Module.DROP_LOCK.enabled && (held.isDamageable() || held.isOf(Items.TOTEM_OF_UNDYING))) {
            cir.setReturnValue(false);
        }
    }
}
