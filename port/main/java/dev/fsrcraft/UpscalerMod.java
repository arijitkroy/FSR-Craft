package dev.fsrcraft;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UpscalerMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("FSRCraft");

    private boolean notified;

    @Override public void onInitializeClient() {
        boolean disabled = RendererCompat.blocked();
        if (disabled) LOGGER.warn(RendererCompat.reason());
        else {
            UpscalerConfig.load();
            HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("fsrcraft", "fps"), FrameGenStats::draw);
        }
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("fsrcraft", "fsrcraft"));
        // Keep existing key bindings unless the old mod still owns the translation key.
        var loader = FabricLoader.getInstance();
        boolean legacy = loader.isModLoaded("fsr_ultimate") || loader.isModLoaded("mcupscaler");
        String key = legacy ? "key.fsrcraft.conflict" : "key.mcupscaler.menu";
        var menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(key, InputConstants.KEY_F6, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!disabled) {
                VitrailCompat.tick();
            } else if (!notified && client.player != null && client.level != null) {
                client.player.sendSystemMessage(Component.literal(RendererCompat.reason()));
                notified = true;
            }
            while (menu.consumeClick()) {
                if (client.level != null && client.gui.screen() == null && client.gui.overlay() == null) {
                    client.gui.setScreen(new FsrScreen());
                }
            }
        });
    }
}
