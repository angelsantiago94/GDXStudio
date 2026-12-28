package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VisualDiffTest {
    private static Path write(Path dir, String name, int color) throws Exception {
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 4; y++)
            for (int x = 0; x < 4; x++) image.setRGB(x, y, color);
        Path target = dir.resolve(name);
        ImageIO.write(image, "png", target.toFile());
        return target;
    }

    @Test
    void identicalImagesMatch(@TempDir Path dir) throws Exception {
        VisualDiff.Result result = VisualDiff.compare(write(dir, "a.png", 0xFF0000), write(dir, "b.png", 0xFF0000));
        assertEquals(0.0, result.fraction());
        assertTrue(result.matches(0.01));
    }

    @Test
    void differentImagesDiffer(@TempDir Path dir) throws Exception {
        VisualDiff.Result result = VisualDiff.compare(write(dir, "a.png", 0xFF0000), write(dir, "b.png", 0x00FF00));
        assertEquals(1.0, result.fraction());
        assertFalse(result.matches(0.01));
    }
}
