package ru.rwvisual.mixin;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Fog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Module;

/** Убирает туман под водой и в лаве. */
@Mixin(BackgroundRenderer.class)
public class FogMixin {
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void rwvisual$clear(CallbackInfoReturnable<Fog> cir) {
        CameraSubmersionType type = MinecraftClient.getInstance().gameRenderer.getCamera().getSubmersionType();
        if ((type == CameraSubmersionType.WATER && Module.WATER_VIEW.enabled)
                || (type == CameraSubmersionType.LAVA && Module.LAVA_VIEW.enabled)) {
            cir.setReturnValue(Fog.DUMMY);
        }
    }
}
