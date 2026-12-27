package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProjectConfigTest {
    @TempDir Path root;

    @Test
    void detectsAssetsDir() throws Exception {
        Files.createDirectories(root.resolve("android/assets"));
        assertEquals(root.resolve("android/assets"), ProjectConfig.detectAssetsDir(root));
    }

    @Test
    void saveAndLoadRoundTrip() throws Exception {
        ProjectConfig config = new ProjectConfig();
        config.assetsDir = "android/assets";
        config.save(root);
        ProjectConfig loaded = ProjectConfig.load(root);
        assertNotNull(loaded);
        assertEquals("android/assets", loaded.assetsDir);
    }

    @Test
    void loadReturnsNullWhenMissing() {
        assertNull(ProjectConfig.load(root));
    }
}
