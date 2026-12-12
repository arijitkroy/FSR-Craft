package dev.fsrcraft;

import java.lang.reflect.Method;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

public final class IrisCompat {
    private static final class Hooks {
        static final Method PACK_NAME = findPackName();

        private static Method findPackName() {
            if (!FabricLoader.getInstance().isModLoaded("iris")) return null;
            try {
                return Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPackName");
            } catch (ReflectiveOperationException | LinkageError e) {
                UpscalerMod.LOGGER.warn("Iris shader pack detection unavailable", e);
                return null;
            }
        }
    }

    private static boolean failed;

    static String packName() {
        if (failed || Hooks.PACK_NAME == null) return null;
        try {
            return (String) Hooks.PACK_NAME.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            UpscalerMod.LOGGER.warn("Could not read the active Iris pack", e);
            return null;
        }
    }

    static boolean eclipse(String pack) {
        if (pack == null) return false;
        String name = pack.toLowerCase(Locale.ROOT).replaceAll("[ _-]", "");
        return name.startsWith("eclipseshader");
    }

    public static boolean staleDepth(Object previous, Object next, int cached, int incoming) {
        return previous != next && cached == incoming;
    }
}
