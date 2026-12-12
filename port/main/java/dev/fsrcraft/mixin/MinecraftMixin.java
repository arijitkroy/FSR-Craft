package dev.fsrcraft.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.api.device.GpuSurface;
import dev.fsrcraft.Reflex;
import dev.fsrcraft.WorldUpscaler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NVIDIA Reflex's frame boundaries (its sleep before the input is read, and the start of the rendering), and frame
 * generation's hooks around presenting: on macOS its presenter shows the frames instead of Minecraft's swapchain (see
 * {@link WorldUpscaler#shouldAcquireSwapchain}); the overlay counts generated frames separately.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

	@Inject(method = "run", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/systems/RenderSystem;pollEvents(Lcom/mojang/blaze3d/platform/SDLEventHandler;)V"))
	private void mcupscaler$reflexSleep(CallbackInfo ci) {
		Reflex.frameStart();
	}

	@Inject(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render()V"))
	private void mcupscaler$renderStart(CallbackInfo ci) {
		Reflex.renderStart();
	}

	/** No swapchain image while the macOS presenter is live: Minecraft then skips its blit and present too. */
	@WrapWithCondition(
		method = "renderFrame",
		at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuSurface;acquireNextTexture()V")
	)
	private boolean mcupscaler$skipAcquireForFrameGen(GpuSurface surface) {
		return WorldUpscaler.shouldAcquireSwapchain();
	}

	@Inject(
		method = "renderFrame",
		at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=swapchainBlit")
	)
	private void mcupscaler$beforeSwapchainBlit(CallbackInfo ci) {
		WorldUpscaler.beforeSwapchainBlit((Minecraft)(Object)this);
    }

    @Inject(method = "renderFrame", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lcom/mojang/renderpearl/api/device/GpuSurface;present()V"))
    private void fsrcraft$countPresented(CallbackInfo ci) {
        WorldUpscaler.takeGeneratedFrames();
	}

	@Inject(
		method = "renderFrame",
		at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=present")
	)
	private void mcupscaler$beforePresent(CallbackInfo ci) {
		WorldUpscaler.beforePresent();
	}
}
