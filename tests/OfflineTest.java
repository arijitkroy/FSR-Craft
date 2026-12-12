package dev.fsrcraft;

import java.nio.file.*;
import static dev.fsrcraft.UpscalerConfig.*;

public class OfflineTest {
    public static void main(String[] args) throws Exception {
        var compatible = java.util.Map.of("iris", "Iris", "sodium", "Sodium", "distanthorizons", "Distant Horizons",
            "fsrcraft", "FSRCraft", "unrelated", "Super Resolution");
        assert RendererCompat.conflicts(compatible).isEmpty();
        for (String id : java.util.List.of("siris", "super_resolution", "fsr-reloaded", "mcupscaler", "mc-dlss", "fsr_ultimate")) {
            assert RendererCompat.conflicts(java.util.Map.of(id, "Example")).equals(java.util.List.of("Example"));
        }
        assert RendererCompat.conflicts(java.util.Map.of("siris","SIRIS","mcupscaler","MCUpscaler"))
            .equals(java.util.List.of("SIRIS","MCUpscaler"));
        System.out.println("Conflict ID, display name and compatible mod checks passed");
        Object depth = new Object();
        assert IrisCompat.staleDepth(depth, new Object(), 1, 1);
        assert !IrisCompat.staleDepth(depth, depth, 1, 1);
        assert !IrisCompat.staleDepth(depth, new Object(), 1, 2);
        assert IrisCompat.eclipse("Eclipse-Shader-Unstable.zip");
        assert !IrisCompat.eclipse(null) && !IrisCompat.eclipse("Other.zip");
        Jitter jitter = new Jitter();
        jitter.advance(1707, 960, 1.5);
        assert jitter.pixelY() != 0;
        jitter.clear();
        var projection = new org.joml.Matrix4f().perspective(1F, 1.77F, .05F, 512F);
        assert jitter.apply(new org.joml.Matrix4f(projection), 1).equals(projection, 0F);
        assert jitter.pixelX() == 0 && jitter.pixelY() == 0;
        System.out.println("Depth target identity and Eclipse projection checks passed");
        DxgiPacer pacer = new DxgiPacer();
        StringBuilder order = new StringBuilder();
        Runnable blit = () -> order.append(pacer.source(10)).append(' ');
        Runnable submit = () -> order.append("submit ");
        Runnable present = () -> order.append("present ");
        assert !pacer.presentExtra(0, blit, submit, present);
        assert order.isEmpty();
        assert pacer.presentExtra(20, () -> {
            assert pacer.inGeneratedPass();
            assert !pacer.presentExtra(30, blit, submit, present);
            blit.run();
        }, submit, present);
        blit.run();
        submit.run();
        present.run();
        assert order.toString().equals("20 submit present 10 submit present ");
        order.setLength(0);
        try {
            pacer.presentExtra(20, blit, () -> { throw new IllegalStateException("test"); }, present);
            throw new AssertionError("Failed submit must propagate");
        } catch (IllegalStateException expected) {
            assert order.toString().equals("20 ");
            assert !pacer.inGeneratedPass() && pacer.source(10) == 10;
        }
        System.out.println("DXGI ordering, skipped frame and failure cleanup checks passed");
        long time = 1_000_000_000L;
        assert FrameGenStats.record(time, 0) == null;
        for (int i = 1; i <= 50; i++) {
            var sample = FrameGenStats.record(time += 20_000_000L, i <= 37 ? 1 : 0);
            if (i < 50) assert sample == null;
            else assert sample.label().equals("Real 50  |  Generated 37  |  87 FPS");
        }
        for (int i = 1; i <= 100; i++) {
            var sample = FrameGenStats.record(time += 10_000_000L, 0);
            if (i == 100) assert sample.real() == 100 && sample.generated() == 0;
        }
        assert FrameGenStats.record(time + 4_000_000_000L, 0) == null;
        System.out.println("Independent real and generated FPS checks passed");
        var dir = Files.createTempDirectory("fsr-test");
        var file = dir.resolve("fsrcraft.properties");
        Path legacy = dir.resolve("fsr-ultimate.properties");
        try {
            assert !enabled && upscaler == Upscaler.FSR && frameGeneration == FrameGeneration.OFF;
            Files.writeString(legacy, "quality=BALANCED");
            load(file);
            assert quality == Quality.BALANCED && Files.mismatch(legacy, file) == -1;
            Files.writeString(legacy, "quality=PERFORMANCE");
            load(file);
            assert quality == Quality.BALANCED;
            System.out.println("FSRCraft config migration and precedence passed");
            float[] expected = {0, 1, 1F/1.5F, 1F/1.7F, .5F, 1F/3, .75F};
            for (Quality q : Quality.values()) {
                assert q.usesCustomScale() == (q == Quality.CUSTOM);
                quality = q;
                if (q != Quality.AUTO && q != Quality.CUSTOM) {
                    customScale = 1F;
                    assert Math.abs(renderScale() - expected[q.ordinal()]) < .00001;
                    customScale = .75F;
                }
                frameGeneration = FrameGeneration.FSR;
                boolean visible = q.ordinal() % 2 == 0;
                showFps = visible;
                assert save(file);
                showFps = !visible;
                quality = null;
                frameGeneration = FrameGeneration.OFF;
                load(file);
                assert showFps == visible && quality == q && frameGeneration == FrameGeneration.FSR;
                if (q != Quality.AUTO) assert Math.abs(renderScale() - expected[q.ordinal()]) < .00001;
            }
            Files.writeString(file, "quality=bad\ncustomScale=NaN\nsharpness=Infinity");
            load(file);
            assert quality == Quality.AUTO && customScale == .75F && sharpness == .5F;
            System.out.println("Config and scaling checks passed");
            byte[][] shaders = Shaders.compileAll();
            assert shaders.length == 5;
            for (byte[] shader : shaders) {
                assert java.nio.ByteBuffer.wrap(shader).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt() == 0x07230203;
            }
            System.out.println("Five SPIR-V shaders compiled");
        } finally {
            Files.deleteIfExists(legacy);
            Files.deleteIfExists(file);
            Files.delete(dir);
        }
    }
}
