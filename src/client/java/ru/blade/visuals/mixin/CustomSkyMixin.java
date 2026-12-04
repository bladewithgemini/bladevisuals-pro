package ru.blade.visuals.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.blade.visuals.BladeVisualsClient;

@Mixin(LevelRenderer.class)
public class CustomSkyMixin {

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void onRenderSky(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        if (BladeVisualsClient.customSkyMode == 0) return;
        ci.cancel();

        int topColor;
        int horizonColor;

        switch (BladeVisualsClient.customSkyMode) {
            case 1 -> { topColor = 0xFF060B19; horizonColor = 0xFF00A8CC; } // Неон Ночь
            case 2 -> { topColor = 0xFF140524; horizonColor = 0xFFD81B60; } // Киберпанк
            case 3 -> { topColor = 0xFF0D0204; horizonColor = 0xFFB71C1C; } // Кровавая Луна
            default -> { topColor = 0xFF040407; horizonColor = 0xFF0E1018; } // Космос
        }

        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(CoreShaders.POSITION_COLOR);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);

        // Верхняя точка (зенит)
        buffer.addVertex(frustumMatrix, 0.0f, 100.0f, 0.0f).setColor(topColor);

        int segments = 32;
        float radius = 100.0f;
        float yBottom = -40.0f;

        for (int i = 0; i <= segments; i++) {
            double angle = (2.0 * Math.PI * i) / segments;
            float x = (float) (Math.cos(angle) * radius);
            float z = (float) (Math.sin(angle) * radius);
            buffer.addVertex(frustumMatrix, x, yBottom, z).setColor(horizonColor);
        }

        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
    }
}
