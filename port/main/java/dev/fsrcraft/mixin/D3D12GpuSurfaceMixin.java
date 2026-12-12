package dev.fsrcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import org.spongepowered.asm.mixin.Final;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
import com.mojang.renderpearl.backend.vulkan.D3D12GpuSurface;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.util.dx.d3d12.D3D12CommandQueue;
import dev.fsrcraft.DlssNative;
import dev.fsrcraft.UpscalerMod;
import dev.fsrcraft.DxgiPacer;
import dev.fsrcraft.FrameGen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(D3D12GpuSurface.class)
abstract class D3D12GpuSurfaceMixin {
    @Shadow private GpuSurface.PresentMode mode;
    @Shadow @Final private D3D12CommandQueue commandQueue;
    @Unique private boolean pacingStarted;
    @Unique private boolean pacingFailed;
    @Shadow private int swapchainWidth;
    @Shadow private int swapchainHeight;
    @Shadow @Final private VulkanDevice vulkanDevice;
    @Shadow public abstract void blitFromTexture(CommandEncoderBackend encoder, GpuTextureView view);
    @Shadow public abstract void present();

    @Unique private final DxgiPacer ultimatePacer = new DxgiPacer();

    @Inject(method = "configure", at = @At("RETURN"))
    private void ultimateConfigured(CallbackInfo ci) {
        FrameGen.configureDxgi(true);
    }

    @Inject(method = "destroySwapchain", at = @At("RETURN"))
    private void ultimateRelease(CallbackInfo ci) {
        // Vanilla has drained the queue before releasing its swapchain.
        if (pacingStarted || pacingFailed) DlssNative.paceDxgi(0);
        pacingStarted = pacingFailed = false;
        FrameGen.configureDxgi(false);
    }

    @ModifyExpressionValue(method = "blitFromTexture", at = @At(value = "INVOKE",
        target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanGpuTexture;vkImage()J"))
    private long ultimateSource(long original) {
        return ultimatePacer.source(original);
    }

    @Inject(method = "blitFromTexture", at = @At("HEAD"))
    private void ultimateBlit(CommandEncoderBackend backend, GpuTextureView view, CallbackInfo ci) {
        // Re-enter vanilla once for the interpolated image, then let the outer call
        // fetch the next DXGI back buffer and copy the untouched real frame.
        if (ultimatePacer.inGeneratedPass() || !(backend instanceof VulkanCommandEncoder encoder)) return;
        boolean resized = view.getWidth(0) != swapchainWidth || view.getHeight(0) != swapchainHeight;
        long generated = FrameGen.recordDxgi(encoder, view, resized);
        if (generated == 0) return;
        if (ultimatePacer.presentExtra(generated, () -> blitFromTexture(backend, view),
                () -> ultimateFlush(encoder), this::present)) {
            FrameGen.countDxgiFrame();
            if (!pacingFailed && mode == GpuSurface.PresentMode.IMMEDIATE) {
                int result = DlssNative.paceDxgi(commandQueue.address().address());
                if (result < 0) {
                    pacingFailed = true;
                    UpscalerMod.LOGGER.warn("DXGI pacing unavailable, continuing without queue spacing");
                } else if (!pacingStarted) {
                    UpscalerMod.LOGGER.info("DXGI immediate presentation pacing active");
                    pacingStarted = true;
                }
            }
        }
    }

    @Unique
    private void ultimateFlush(VulkanCommandEncoder encoder) {
        // The vanilla DXGI blit ends the command buffer and records a shared fence
        // signal. Flush just that queue batch. Only the real frame should rotate
        // command pools, advance the frame timeline and wait for older frames.
        VulkanCommandEncoderAccessor access = (VulkanCommandEncoderAccessor)encoder;
        access.fsrcraft$submission().close();
        access.fsrcraft$submission(vulkanDevice.graphicsQueue().beginSubmit());
    }
}
