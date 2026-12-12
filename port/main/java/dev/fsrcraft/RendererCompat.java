package dev.fsrcraft;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;

/** Decide before mixins apply. A competing renderer can own the swapchain even when idle. */
final class RendererCompat {
    private static final List<String> CONFLICTS = List.of(
        "siris", "mcupscaler", "mc-dlss", "super_resolution", "fsr-reloaded", "fsr_ultimate"
    );

    private static final class Installed {
        static final List<String> names = detect();

        private static List<String> detect() {
            Map<String, String> loaded = new TreeMap<>();
            for (var mod : FabricLoader.getInstance().getAllMods()) {
                var metadata = mod.getMetadata();
                loaded.put(metadata.getId(), metadata.getName());
            }
            return conflicts(loaded);
        }
    }

    static List<String> conflicts(Map<String, String> loaded) {
        return CONFLICTS.stream().filter(loaded::containsKey)
            .map(id -> loaded.get(id).isBlank() ? id : loaded.get(id)).toList();
    }

    static boolean blocked() {
        return !Installed.names.isEmpty();
    }

    static List<String> names() {
        return Installed.names;
    }

    static String reason() {
        return "FSRCraft disabled. Conflicting upscaler(s) - " + String.join(", ", names());
    }
}
