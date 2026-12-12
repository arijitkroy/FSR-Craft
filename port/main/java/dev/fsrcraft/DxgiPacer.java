package dev.fsrcraft;

/** Select the generated source only during its own nested DXGI blit. */
public final class DxgiPacer {
    private long generatedImage;

    public boolean inGeneratedPass() {
        return generatedImage != 0;
    }

    public long source(long original) {
        return inGeneratedPass() ? generatedImage : original;
    }

    /** A submitted Vulkan signal must precede the corresponding DXGI present. */
    public boolean presentExtra(long image, Runnable blit, Runnable submit, Runnable present) {
        if (inGeneratedPass()) return false;
        if (image == 0) return false;
        generatedImage = image;
        try {
            blit.run();
            submit.run();
            present.run();
            return true;
        } finally {
            generatedImage = 0;
        }
    }

}
