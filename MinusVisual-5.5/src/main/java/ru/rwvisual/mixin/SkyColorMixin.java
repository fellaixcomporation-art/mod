package ru.rwvisual.mixin;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Config;
import ru.rwvisual.Sky;

@Mixin(ClientWorld.class)
public class SkyColorMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void rwvisual$sky(CallbackInfoReturnable<Integer> cir) {
        if (Sky.active() && Config.skyPaint) cir.setReturnValue(0xFF000000 | Config.skyRgb);
    }
}
