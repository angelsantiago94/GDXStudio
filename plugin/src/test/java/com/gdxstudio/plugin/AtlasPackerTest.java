package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AtlasPackerTest {
    @TempDir Path dir;

    @Test
    void packsImagesIntoAtlas() throws Exception {
        Path input = dir.resolve("raw");
        Files.createDirectories(input);
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(image, "png", input.resolve("sprite.png").toFile());
        Path output = dir.resolve("atlas");
        AtlasPacker.pack(input, output);
        assertTrue(Files.isRegularFile(dir.resolve("atlas.atlas")));
        assertTrue(Files.isRegularFile(dir.resolve("atlas.png")));
        assertTrue(Files.readString(dir.resolve("atlas.atlas")).contains("sprite"));
    }

    @Test
    void rejectsMissingInput() {
        assertThrows(Exception.class, () -> AtlasPacker.pack(dir.resolve("nope"), dir.resolve("atlas")));
    }
}
