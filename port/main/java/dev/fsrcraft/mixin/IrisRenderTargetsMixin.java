package dev.fsrcraft.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.fsrcraft.IrisCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.RenderTargets", remap = false)
abstract class IrisRenderTargetsMixin {
    @Shadow private GpuTexture currentDepthTexture;
    @Shadow private int cachedDepthBufferVersion;

    // Iris versions are local to each RenderTarget. Force its normal attachment
    // refresh when switching between two different textures with equal versions.
    @Inject(method = "resizeIfNeeded", at = @At("HEAD"), require = 0)
    private void fsrcraft$refreshDepth(int version, GpuTexture next, int width, int height,
            @Coerce Object format, @Coerce Object directives, CallbackInfoReturnable<Boolean> ci) {
        if (IrisCompat.staleDepth(currentDepthTexture, next, cachedDepthBufferVersion, version)) {
            cachedDepthBufferVersion = ~version;
        }
    }
}
