package com.gdxstudio.plugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Set;
import java.util.function.Consumer;

/** Vigila el directorio de assets (Skin/atlas/fuentes/imágenes) y avisa de
 *  cambios para refrescar la vista previa (RF-18). Hilo daemon, sin bloquear la UI. */
public final class AssetWatcher implements AutoCloseable {
    private static final Set<String> EXTENSIONS = Set.of(".json", ".png", ".ttf", ".otf", ".atlas", ".pack");

    private final Path dir;
    private final Consumer<Path> onChange;
    private volatile boolean running = true;
    private final Thread thread;

    public AssetWatcher(Path dir, Consumer<Path> onChange) {
        this.dir = dir;
        this.onChange = onChange;
        this.thread = new Thread(this::run, "GdxStudio-assets");
        this.thread.setDaemon(true);
    }

    public void start() {
        thread.start();
    }

    @Override
    public void close() {
        running = false;
        thread.interrupt();
    }

    private void run() {
        if (dir == null || !Files.isDirectory(dir)) return;
        try (WatchService service = dir.getFileSystem().newWatchService()) {
            dir.register(service, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_CREATE);
            while (running) {
                WatchKey key = service.take();
                for (var event : key.pollEvents()) {
                    Path changed = dir.resolve((Path) event.context());
                    if (isAsset(changed)) {
                        try {
                            Thread.sleep(300);
                        } catch (InterruptedException ignored) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                        onChange.accept(changed);
                    }
                }
                key.reset();
            }
        } catch (InterruptedException ignored) {
            // Parada solicitada.
        } catch (IOException ignored) {
            // Sin directorio vigilable: la vista previa se actualiza al editar.
        }
    }

    private static boolean isAsset(Path path) {
        String name = path.getFileName().toString().toLowerCase();
        return EXTENSIONS.stream().anyMatch(name::endsWith);
    }
}
