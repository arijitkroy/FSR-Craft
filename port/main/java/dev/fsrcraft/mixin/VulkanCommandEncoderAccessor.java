package dev.fsrcraft.mixin;

import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.gen.Accessor;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue;

/** The command buffer Minecraft is recording (begun on demand), so DLSS can be recorded between its commands. */
@Mixin(VulkanCommandEncoder.class)
public interface VulkanCommandEncoderAccessor {
    @Accessor("submissionBuilder")
    VulkanQueue.Submission fsrcraft$submission();

    @Accessor("submissionBuilder")
    void fsrcraft$submission(VulkanQueue.Submission next);

    @Invoker("commandBuffer")
	VkCommandBuffer mcupscaler$commandBuffer();
}
