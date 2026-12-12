package dev.fsrcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Count real render passes and successful extra presents independently. */
final class FrameGenStats {
    record Sample(int real, int generated) {
        String label() {
            return "Real " + real + "  |  Generated " + generated + "  |  " + (real + generated) + " FPS";
        }
    }

    private static long start;
    private static int rendered, generated;
    private static volatile String label = "Measuring FPS...";

    private FrameGenStats() {}

    static void frame(int extra) {
        Sample sample = record(System.nanoTime(), extra);
        if (sample != null) label = sample.label();
    }

    static Sample record(long now, int extra) {
        long elapsed = now - start;
        if (start == 0 || elapsed > 3_000_000_000L) {
            start = now;
            rendered = generated = 0;
            label = "Measuring FPS...";
            return null;
        }
        rendered++;
        generated += extra;
        if (elapsed < 1_000_000_000L) return null;
        double scale = 1_000_000_000.0 / elapsed;
        Sample sample = new Sample((int)Math.round(rendered * scale), (int)Math.round(generated * scale));
        start = now;
        rendered = generated = 0;
        return sample;
    }

    static void draw(GuiGraphicsExtractor graphics) {
        if (!UpscalerConfig.showFps) return;
        var font = Minecraft.getInstance().font;
        String text = label;
        graphics.fill(5, 5, 16 + font.width(text), 20, 0xb0101722);
        graphics.fill(5, 5, 7, 20, 0xff75e6bc);
        graphics.text(font, text, 11, 9, 0xfff2f7fa, false);
    }
}
