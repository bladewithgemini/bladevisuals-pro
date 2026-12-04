package ru.blade.visuals.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.blade.visuals.BladeVisualsClient;

@Mixin(OverlayTexture.class)
public class HitColorMixin {
    @Shadow @Final private DynamicTexture texture;
    @Unique private int lastMode = -1;

    @Inject(method = "setupRenderState", at = @At("HEAD"))
    private void updateHitColor(CallbackInfo ci) {
        if (lastMode == BladeVisualsClient.hitColorMode || this.texture == null) return;
        lastMode = BladeVisualsClient.hitColorMode;
        NativeImage img = this.texture.getPixels();
        if (img == null) return;

        int color = switch (lastMode) {
            case 1 -> 0xB2FF2A85; // Малиновый
            case 2 -> 0xB2FF8800; // Неон-голубой
            case 3 -> 0xB200D4FF; // Золотой
            case 4 -> 0xB2FF00AA; // Фиолетовый
            default -> 0xB20000FF; // Ванильный красный
        };

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) {
                img.setPixel(x, y, color);
            }
        }
        this.texture.upload();
    }
}
