package dev.fsrcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.backend.vulkan.VulkanFeatureSets;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import com.mojang.renderpearl.backend.vulkan.init.VulkanFeature;
import com.mojang.renderpearl.backend.vulkan.init.VulkanPNextStruct;
import java.util.HashSet;
import java.util.Set;
import org.lwjgl.vulkan.VkPhysicalDeviceSubgroupSizeControlFeaturesEXT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Request the optional Vulkan features used by the FSR shader variants. */
@Mixin(VulkanFeatureSets.class)
public class VulkanFeaturesMixin {
    /** FSR's fp16 shader variants: 16-bit floats and integers in shaders and in storage buffers. */
	@Unique
	private static final FeatureSet MCUPSCALER$FSR_FP16 = new FeatureSet(
		"FSR: 16-bit shader types",
		Set.of(),
		Set.of(
			new VulkanFeature(VulkanFeatureSets.VK12_FEATURES_STRUCT, "shaderFloat16"),
			new VulkanFeature(VulkanFeatureSets.VK10_FEATURES_STRUCT, "shaderInt16"),
			new VulkanFeature(VulkanFeatureSets.VK11_FEATURES_STRUCT, "storageBuffer16BitAccess"),
			new VulkanFeature(VulkanFeatureSets.VK11_FEATURES_STRUCT, "uniformAndStorageBuffer16BitAccess")
		)
	);

	/** FSR's wave64 shader variants (AMD GPUs; NVIDIA's subgroups are always 32 wide). */
	@Unique
	private static final FeatureSet MCUPSCALER$FSR_SUBGROUP_SIZE = new FeatureSet(
		"FSR: subgroup size control",
		Set.of("VK_EXT_subgroup_size_control"),
		Set.of(
			new VulkanFeature(new VulkanPNextStruct(VkPhysicalDeviceSubgroupSizeControlFeaturesEXT.class), "subgroupSizeControl"),
			new VulkanFeature(new VulkanPNextStruct(VkPhysicalDeviceSubgroupSizeControlFeaturesEXT.class), "computeFullSubgroups")
		)
	);

	@ModifyReturnValue(method = "optionalFeatureSets", at = @At("RETURN"))
    private static Set<FeatureSet> ultimateFeatures(Set<FeatureSet> sets) {
        Set<FeatureSet> enabled = new HashSet<>(sets);
        // Our compute passes use push descriptors even when no other mod asks for them.
        enabled.add(new FeatureSet("FSRCraft: push descriptors", Set.of("VK_KHR_push_descriptor"), Set.of()));
        enabled.add(MCUPSCALER$FSR_FP16);
        enabled.add(MCUPSCALER$FSR_SUBGROUP_SIZE);
        return enabled;
    }
}
