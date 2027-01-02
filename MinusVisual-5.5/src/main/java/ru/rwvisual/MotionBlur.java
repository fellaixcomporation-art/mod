package ru.rwvisual;

import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Размытие в движении: поверх нового кадра полупрозрачно рисуется предыдущий. */
public final class MotionBlur {
    private static SimpleFramebuffer previous;
    private static boolean filled;

    private static float lastYaw, lastPitch;

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        Module m = Module.MOTION_BLUR;
        if (!m.enabled || m.power <= 0 || client.world == null) {
            filled = false;
            return;
        }
        Framebuffer main = client.getFramebuffer();
        if (previous == null || previous.textureWidth != main.textureWidth
                || previous.textureHeight != main.textureHeight) {
            if (previous != null) previous.delete();
            previous = new SimpleFramebuffer(main.textureWidth, main.textureHeight, false);
            filled = false;
        }
        // ниже 0.1 шейдер игры выбрасывает пиксели, поэтому шкала начинается чуть выше
        // размываем только пока крутится камера, чтобы стоя картинка оставалась чёткой
        float yaw = client.gameRenderer.getCamera().getYaw();
        float pitch = client.gameRenderer.getCamera().getPitch();
        float turn = Math.abs(MathHelper.wrapDegrees(yaw - lastYaw)) + Math.abs(pitch - lastPitch);
        lastYaw = yaw;
        lastPitch = pitch;
        if (filled && turn > 0.05f) {
            float strength = (0.11f + Math.min(100, m.power) / 100f * 0.75f) * Math.min(1f, turn / 1.5f);
            draw(Math.max(0.11f, strength));
        }

        // запоминаем кадр
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previous.fbo);
        GL30.glBlitFramebuffer(0, 0, main.textureWidth, main.textureHeight, 0, 0, main.textureWidth,
                main.textureHeight, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        // прозрачность сохранённого кадра делаем полной
        opaque(previous.fbo);
        // и кадр игры тоже, иначе поверх него просвечивает интерфейс
        opaque(main.fbo);
        main.beginWrite(false);
        filled = true;
    }

    private static void opaque(int fbo) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        RenderSystem.colorMask(false, false, false, true);
        RenderSystem.clearColor(0f, 0f, 0f, 1f);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT);
        RenderSystem.colorMask(true, true, true, true);
    }

    private static void draw(float strength) {
        int alpha = (int) (strength * 255);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0f, 1f, 0f, 1f, -1f, 1f),
                ProjectionType.ORTHOGRAPHIC);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        // меняем только цвет: прозрачность экрана не трогаем
        RenderSystem.colorMask(true, true, true, false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        RenderSystem.setShaderTexture(0, previous.getColorAttachment());
        BufferBuilder buffer = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        buffer.vertex(0f, 0f, 0f).texture(0f, 0f).color(255, 255, 255, alpha);
        buffer.vertex(1f, 0f, 0f).texture(1f, 0f).color(255, 255, 255, alpha);
        buffer.vertex(1f, 1f, 0f).texture(1f, 1f).color(255, 255, 255, alpha);
        buffer.vertex(0f, 1f, 0f).texture(0f, 1f).color(255, 255, 255, alpha);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        view.popMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
}
