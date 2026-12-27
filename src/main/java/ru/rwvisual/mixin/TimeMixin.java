package ru.rwvisual.mixin;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Module;

@Mixin(ClientWorld.Properties.class)
public class TimeMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void rwvisual$time(CallbackInfoReturnable<Long> cir) {
        if (Module.TIME_CHANGER.enabled) {
            cir.setReturnValue(new long[]{12800L, 18000L, 6000L, 1000L}[Module.TIME_CHANGER.option]);
        }
    }
}
