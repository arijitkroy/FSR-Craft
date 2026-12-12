package dev.fsrcraft;

import static dev.fsrcraft.UpscalerConfig.*;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class FsrScreen extends Screen {
    private final boolean disabled = RendererCompat.blocked();
    private final boolean spatial = !disabled && WorldUpscaler.needsVulkan();
    private boolean saveFailed;
    private Button custom;
    private boolean active = enabled;
    private Quality mode = quality;
    private int scale = Math.round(customScale * 100);
    private int sharp = Math.round(sharpness * 10);
    private boolean frames = frameGeneration == FrameGeneration.FSR;
    private boolean fps = showFps;
    private boolean lod = textureLodCorrection;

    FsrScreen() {
        super(Component.literal("FSRCraft"));
    }

    private Button row(int n, Supplier<String> text, Runnable change) {
        return addRenderableWidget(Button.builder(Component.literal(text.get()), b -> {
            change.run();
            b.setMessage(Component.literal(text.get()));
        }).bounds(width / 2 - 112, height / 2 - 74 + n * 21, 224, 20).build());
    }

    @Override protected void init() {
        if (disabled) {
            addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(width / 2 - 80, height / 2 + 66, 160, 20).build());
            return;
        }
        row(0, () -> "Upscaling: " + (active ? "On" : "Off"), () -> active = !active);
        row(1, () -> "Mode: " + (spatial && mode == Quality.DLAA ? "Native" : mode.displayName()),
            () -> {
                mode = Quality.values()[(mode.ordinal() + 1) % Quality.values().length];
                refreshCustom();
            });
        custom = row(2, this::customLabel, () -> {
            scale = scale >= 100 ? 35 : Math.min(100, scale + 5);
        });
        refreshCustom();
        row(3, () -> "Sharpness: " + sharp * 10 + "%", () -> sharp = (sharp + 1) % 11).active = !spatial;
        boolean supported = WorldUpscaler.isFrameGenAvailable(FrameGeneration.FSR);
        boolean available = FrameGen.hasSurface() && supported;
        row(4, () -> "Frame generation: " + (spatial ? "Needs Vulkan" :
            !supported ? "FSR unavailable" :
            !FrameGen.hasSurface() ? "No swapchain" : frames ? "2x" : "Off"),
            () -> frames = !frames).active = available || frames;
        row(5, () -> "Texture LOD correction: " + (lod ? "On" : "Off"), () -> lod = !lod);
        row(6, () -> "FPS indicator: " + (fps ? "On" : "Off"), () -> fps = !fps);
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
            .bounds(width / 2 - 112, height / 2 + 77, 109, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Apply"), b -> {
            upscaler = Upscaler.FSR;
            quality = mode;
            customScale = scale / 100F;
            sharpness = sharp / 10F;
            textureLodCorrection = lod;
            showFps = fps;
            enabled = active;
            frameGeneration = frames ? FrameGeneration.FSR : FrameGeneration.OFF;
            saveFailed = !save();
            if (!saveFailed) onClose();
        }).bounds(width / 2 + 3, height / 2 + 77, 109, 20).build());
    }

    private String customLabel() {
        return mode.usesCustomScale() ? "Custom scale: " + scale + "%" : "Custom scale: preset controlled";
    }

    private void refreshCustom() {
        custom.active = mode.usesCustomScale();
        custom.setMessage(Component.literal(customLabel()));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        g.centeredText(font, title, width / 2, height / 2 - 102, 0xffffffff);
        if (disabled) {
            int x = width / 2, y = height / 2;
            g.centeredText(font, "Disabled due to an upscaler conflict", x, y - 78, 0xffffad80);
            int line = y - 57;
            for (String name : RendererCompat.names()) {
                g.centeredText(font, name, x, line, 0xffffffff);
                line += 12;
            }
            g.centeredText(font, "Upscaling and frame generation are off.", x, y + 23, 0xffdddddd);
            g.centeredText(font, "Remove the listed mods and restart to enable.", x, y + 40, 0xffdddddd);
            return;
        }
        if (saveFailed) g.centeredText(font, "Applied for this session. Save failed.", width / 2, height / 2 + 101, 0xffff8888);
        boolean ready = WorldUpscaler.isUpscalerReady(Upscaler.FSR);
        String status = ready ? "AMD FSR 3.1  /  Vulkan" : spatial ? "Bilinear only  /  FSR requires Vulkan" : "FSR unavailable  /  Bilinear fallback";
        if (ready && minecraft.windowSurface().isDXGI()) {
            status = "AMD FSR 3.1  /  Vulkan + DXGI";
            if (FrameGen.dxgiFailed()) {
                status = "DXGI FG failed: switch off and retry";
                ready = false;
            }
        }
        g.centeredText(font, status, width / 2, height / 2 - 89, ready ? 0xff9ee6ce : 0xffffc179);
    }
}
