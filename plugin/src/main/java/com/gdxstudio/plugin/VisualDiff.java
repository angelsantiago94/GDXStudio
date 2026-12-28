package com.gdxstudio.plugin;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/** Compara dos PNG píxel a píxel (D3) y mide la fracción de píxeles distintos. */
public final class VisualDiff {
    public record Result(double fraction, int differingPixels, int width, int height) {
        public boolean matches(double threshold) {
            return fraction <= threshold;
        }
    }

    public static Result compare(Path actual, Path reference) throws IOException {
        BufferedImage a = ImageIO.read(actual.toFile());
        BufferedImage b = ImageIO.read(reference.toFile());
        if (a == null || b == null) throw new IOException("No se pudo leer una de las capturas");
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight())
            return new Result(1.0, a.getWidth() * a.getHeight(), a.getWidth(), a.getHeight());
        int differing = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (Math.abs(a.getRGB(x, y) - b.getRGB(x, y)) > 0x010101) differing++;
            }
        }
        return new Result((double) differing / (a.getWidth() * a.getHeight()), differing,
                a.getWidth(), a.getHeight());
    }

    private VisualDiff() {}
}
