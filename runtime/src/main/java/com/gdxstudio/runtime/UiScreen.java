package com.gdxstudio.runtime;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Pantalla construida desde un .ui.json: raíz, búsqueda por id y recarga. */
public final class UiScreen {
    private Actor root;
    private final java.util.Map<String, Actor> byId;
    private final List<Consumer<UiScreen>> reloadHandlers = new ArrayList<>();
    private boolean hotReload;
    private FileHandle source;
    private FileHandle skinFile;
    private Skin skin;
    private Watcher watcher;

    UiScreen(Actor root, java.util.Map<String, Actor> byId) {
        this.root = root;
        this.byId = byId;
    }

    public Actor root() {
        return root;
    }

    /** Busca un actor por id; error claro si no existe o el tipo no coincide. */
    public <T extends Actor> T find(String id, Class<T> type) {
        Actor actor = byId.get(id);
        if (actor == null) throw new UiException("No existe ningún nodo con id '" + id + "'");
        if (!type.isInstance(actor))
            throw new UiException("El nodo '" + id + "' es " + actor.getClass().getSimpleName()
                    + ", no " + type.getSimpleName());
        return type.cast(actor);
    }

    /** Actor asociado a un id, o null si no existe (sin lanzar). */
    public Actor findActor(String id) {
        return byId.get(id);
    }

    /** Id de un actor, o null si no pertenece a esta pantalla. */
    public String idOf(Actor actor) {
        for (java.util.Map.Entry<String, Actor> e : byId.entrySet())
            if (e.getValue() == actor) return e.getKey();
        return null;
    }

    /** Se ejecuta al cargar y tras cada recarga, para reenlazar listeners. */
    public void onReload(Consumer<UiScreen> handler) {
        reloadHandlers.add(handler);
        handler.accept(this);
    }

    /** Desactivada por defecto y solo en escritorio. Al guardar el .ui.json (o el
     *  Skin, si se cargó desde fichero) reconstruye la pantalla conservando la
     *  última versión válida ante errores. */
    public void enableHotReload(boolean enabled) {
        this.hotReload = enabled;
        if (enabled) startWatcher(); else stopWatcher();
    }

    public boolean isHotReloadEnabled() {
        return hotReload;
    }

    /** Reconstruye desde el fichero origen; ante error conserva la versión actual. */
    public synchronized void reloadFromFile() {
        if (source == null) return;
        long start = System.nanoTime();
        try {
            UiScreen fresh = UiLoader.buildInternal(UiParser.parse(source.readString()), skin, null, null, false);
            swap(fresh);
            long ms = (System.nanoTime() - start) / 1_000_000;
            if (Gdx.app != null) {
                Gdx.app.log("GdxStudio", "Pantalla recargada en " + ms + " ms");
                if (ms > 500) Gdx.app.error("GdxStudio", "Recarga lenta: " + ms + " ms");
            }
        } catch (Exception e) {
            if (Gdx.app != null)
                Gdx.app.error("GdxStudio", "Recarga fallida, se conserva la última versión válida: " + e.getMessage());
        }
    }

    /** Recarga el Skin desde su fichero y reconstruye; ante error conserva el actual. */
    public void reloadSkin() {
        if (skinFile == null) return;
        try {
            skin = new Skin(skinFile);
            reloadFromFile();
        } catch (Exception e) {
            if (Gdx.app != null)
                Gdx.app.error("GdxStudio", "Skin no recargado, se conserva el actual: " + e.getMessage());
        }
    }

    void setSource(FileHandle source, Skin skin, FileHandle skinFile) {
        this.source = source;
        this.skin = skin;
        this.skinFile = skinFile;
    }

    private void swap(UiScreen fresh) {
        if (root.getParent() != null) {
            Group parent = (Group) root.getParent();
            int index = parent.getChildren().indexOf(root, true);
            parent.removeActor(root);
            parent.addActorAt(index, fresh.root);
        }
        root = fresh.root;
        byId.clear();
        byId.putAll(fresh.byId);
        fireReload();
    }

    private void startWatcher() {
        if (source == null || Gdx.app == null
                || Gdx.app.getType() != Application.ApplicationType.Desktop) return;
        stopWatcher();
        watcher = new Watcher(this, source.file().toPath(),
                skinFile == null ? null : skinFile.file().toPath());
        watcher.start();
    }

    private void stopWatcher() {
        if (watcher != null) {
            watcher.shutdown();
            watcher = null;
        }
    }

    void fireReload() {
        for (Consumer<UiScreen> handler : reloadHandlers) handler.accept(this);
    }

    java.util.Map<String, Actor> byId() {
        return byId;
    }

    /** Hilo daemon que vigila el .ui.json (y el Skin) y recarga en el hilo de render. */
    private static final class Watcher extends Thread {
        private final UiScreen screen;
        private final Path uiFile;
        private final Path skinFilePath;
        private volatile boolean running = true;

        Watcher(UiScreen screen, Path uiFile, Path skinPath) {
            super("GdxStudio-hot-reload");
            setDaemon(true);
            this.screen = screen;
            this.uiFile = uiFile;
            this.skinFilePath = skinPath;
        }

        void shutdown() {
            running = false;
            interrupt();
        }

        @Override
        public void run() {
            Path dir = uiFile.getParent();
            if (dir == null) return;
            try (WatchService service = dir.getFileSystem().newWatchService()) {
                dir.register(service, StandardWatchEventKinds.ENTRY_MODIFY);
                while (running) {
                    WatchKey key = service.take();
                    for (WatchEvent<?> event : key.pollEvents()) {
                        Path changed = dir.resolve((Path) event.context());
                        if (changed.equals(uiFile)) {
                            debounce();
                            Gdx.app.postRunnable(screen::reloadFromFile);
                        } else if (skinFilePath != null && changed.equals(skinFilePath)) {
                            debounce();
                            Gdx.app.postRunnable(screen::reloadSkin);
                        }
                    }
                    key.reset();
                }
            } catch (InterruptedException ignored) {
                // Parada solicitada.
            } catch (IOException ignored) {
                // Sin directorio vigilable: el hot-reload queda inactivo.
            }
        }

        private void debounce() {
            try {
                Thread.sleep(150);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
