package ru.blade.visuals.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.blade.visuals.BladeVisualsClient;

@Mixin(OverlayTexture.class)
public class HitColorMixin {
    @Shadow @Final private DynamicTexture texture;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        BladeVisualsClient.overlayTexture = this.texture;
        BladeVisualsClient.refreshHitColor();
    }
}
