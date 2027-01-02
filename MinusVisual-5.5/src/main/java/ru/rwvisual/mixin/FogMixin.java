package ru.rwvisual.mixin;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rwvisual.Config;
import ru.rwvisual.Module;
import ru.rwvisual.Sky;

/** Видимость в воде и лаве, свой цвет и близость тумана. */
@Mixin(BackgroundRenderer.class)
public class FogMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void rwvisual$color(CallbackInfoReturnable<Vector4f> cir) {
        if (Sky.active() && Config.fogPaint) {
            cir.setReturnValue(new Vector4f(Sky.red(Config.fogRgb), Sky.green(Config.fogRgb), Sky.blue(Config.fogRgb),
                    cir.getReturnValue().w));
        }
    }

    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void rwvisual$fog(Camera camera, BackgroundRenderer.FogType type, Vector4f color, float viewDistance,
                                     boolean thick, float tickDelta, CallbackInfoReturnable<Fog> cir) {
        CameraSubmersionType inside = MinecraftClient.getInstance().gameRenderer.getCamera().getSubmersionType();
        if ((inside == CameraSubmersionType.WATER && Module.WATER_VIEW.enabled)
                || (inside == CameraSubmersionType.LAVA && Module.LAVA_VIEW.enabled)) {
            cir.setReturnValue(Fog.DUMMY);
            return;
        }
        if (!Sky.active() || !Config.fogPaint) return;
        Fog fog = cir.getReturnValue();
        float start = fog.start();
        float end = fog.end();
        // туман неба не двигаем, меняем только расстояние до тумана на местности
        if (type == BackgroundRenderer.FogType.FOG_TERRAIN) {
            start = viewDistance * Config.fogNear;
            end = viewDistance * Math.max(Config.fogNear + 0.08f, Config.fogFar);
        }
        cir.setReturnValue(new Fog(start, end, fog.shape(), Sky.red(Config.fogRgb), Sky.green(Config.fogRgb),
                Sky.blue(Config.fogRgb), 1f));
    }
}
