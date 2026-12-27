package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AssetWatcherTest {
    @TempDir Path dir;

    @Test
    void notifiesOnAssetChange() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try (AssetWatcher watcher = new AssetWatcher(dir, changed -> latch.countDown())) {
            watcher.start();
            Thread.sleep(200);
            Files.writeString(dir.resolve("skin.json"), "{}");
            assertTrue(latch.await(3, TimeUnit.SECONDS));
        }
    }

    @Test
    void ignoresNonAssetFiles() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try (AssetWatcher watcher = new AssetWatcher(dir, changed -> latch.countDown())) {
            watcher.start();
            Thread.sleep(200);
            Files.writeString(dir.resolve("notes.txt"), "hola");
            assertFalse(latch.await(1, TimeUnit.SECONDS));
        }
    }
}
