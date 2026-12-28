# Decisiones — GdxStudio

Fuente de verdad: `docs/DESIGN.md`. Este archivo registra entorno y decisiones
tomadas antes de la fase 0 (requisito §9/§10 del diseño).

## Entorno del agente (verificado 2026-12-27)

- Ubuntu 26.04.1 LTS (Resolute Raccoon), x86_64, kernel 7.0.0-56-generic.
- RAM: 29 GiB. Disco libre en `/`: 391 G.
- JDK: Temurin 25.0.5.1 LTS en `~/.hermes/tools/jdk25` (no hay JDK de sistema;
  exportar `JAVA_HOME` antes de `./gradlew`).
- Git 2.53.0. Android SDK en `~/Android/Sdk` (platform-tools, build-tools,
  cmdline-tools, plataformas). `ANDROID_HOME` no exportado por defecto.
- Red saliente OK, pero el DNS del sistema está roto por Tailscale: el
  MagicDNS (100.100.100.100) devuelve `SERVFAIL` para nombres públicos y
  `/etc/resolv.conf` lo pone primero. Verificado 2026-12-27: `dig @1.1.1.1`
  y `dig @127.0.0.1` (systemd-resolved, con 1.1.1.1 en enp2s0) sí resuelven.
  Fix global (requiere sudo del usuario): `sudo tailscale set --accept-dns=false`.
  Workaround sin sudo, verificado: `scripts/resolve-hosts.sh` genera un
  hosts-file vía `dig @1.1.1.1` para `-Djdk.net.hosts.file` de Gradle, y
  `curl --resolve host:443:<ip>` para peticiones sueltas. `web_search` no se
  arregla con esto (resuelve desde su propio backend).
- **Xvfb sin sudo (2026-12-27)**: Mesa ya estaba instalado en el sistema
    (`libgl1-mesa-dri`, `libglx-mesa0`); solo faltaba Xvfb. Descargados los
    `.deb` sin root (`apt-cache depends` + `curl --resolve` con IPs de
    `dig @1.1.1.1`) y extraídos en `~/opt/xvfb/root`. Verificado: Xvfb
    1280×720×24 con GLX **llvmpipe** (OpenGL 4.6, software). Lanzador:
    `~/opt/xvfb/run.sh <comando>` (DISPLAY=:99). No valida Wayland/GPU/escalado.
- Gradle 9.9.2 y libGDX 1.14.2 ya están en la caché local de Gradle.

## Decisiones

- **D-01 · Versiones verificables offline fijadas ya** en
  `gradle/libs.versions.toml`: gdx 1.14.2, Gradle 9.9.2, Java 25 (confirmados
  en caché/`java -version`).
- **D-02 · Versiones fijadas en línea (2026-12-27, vía workaround DNS)**:
  IntelliJ Platform Gradle Plugin **2.20.1**, IDEA **2026.3.2** (build
  `263.9005.84`), Gradle **9.9.4**, JUnit **5.14.5** (último 5.x estable;
  6.2.0-M1 es milestone y se descarta). Fuentes: `plugins.gradle.org/m2`,
  `data.services.jetbrains.com`, `services.gradle.org/versions/current`,
  Maven Central. `platformVersion` del plugin = `2026.3.2`.
- **D-03 · Nombre del directorio**: el proyecto vive en `GdxSutdio`
  (typo del usuario al crear la carpeta). No se renombra: el nombre del
  artefacto/plugin es `GdxStudio`. Revisar si se quiere renombrar la carpeta.
- **D-04 · Documento de diseño copiado** a `docs/DESIGN.md` como fuente de
  verdad versionada; el adjunto original queda fuera del repo.
- **D-06 · Fase 0 implementada (2026-12-27)**: `renderer` (LWJGL3, ventana
  oculta) envía fotogramas RGB por socket local y recibe MOUSE/DRAG/RESIZE/
  ZOOM/SHUTDOWN; el panel del plugin los muestra y reenvía la entrada. Fat jar
  `renderer-*-all.jar` empaquetado en `plugin/lib/`. Verificado: `./gradlew
  build :plugin:buildPlugin` en verde y smoke test bajo Xvfb (frames
  1280×720, clic+zoom aceptados, apagado limpio). No verificado: clic sobre el
  botón a nivel de píxel, Wayland y escalado fraccional (Fedora).
- **D-07 · Workaround DNS para Gradle**: `JAVA_TOOL_OPTIONS=-Djdk.net.hosts.file=$HOME/.gdxstudio-hosts`
  (aplica a cliente y daemon; `org.gradle.jvmargs` filtra el `-D`). El
  `dependencies { intellijPlatform { intellijIdea(...) } }` de 2.20.1 es una
  extensión del `DependencyHandler`, no del bloque `intellijPlatform {}`.
  `SimpleToolWindowPanel` vive en `com.intellij.openapi.ui` en 2026.3.
- **D-08 · Fase 1 (2026-12-27)**: parser con `JsonReader` de libGDX y
  serializador propio (orden de claves fijo, 2 espacios, solo props
  no-default). APIs verificadas en el jar 1.14.2: `Cell` es clase top-level
  de Scene2D, no `Table.Cell`; `Slider`/`ProgressBar` usan `setRange`/
  `setStepSize` en la fábrica (no hay `setMin`/`setMax`); `Window` no tiene
  `setTitle` (se usa `getTitleLabel()`). `--release 8` solo en `compileJava`;
  los tests usan el toolchain 25. `enableHotReload` guarda el flag sin
  efecto hasta la fase 4.
- **D-11 · Fase 4 (2026-12-27)**: hot-reload en `UiScreen` con `WatchService`
  en hilo daemon + `Gdx.app.postRunnable` (solo `ApplicationType.Desktop`);
  `swap` reemplaza la raíz en su `Group` padre conservando el índice y
  re-dispara `onReload`. Ante error se conserva la última versión válida.
  `UiLoader.load(FileHandle, FileHandle)` carga Skin desde fichero y el
  watcher también recarga el Skin. El runtime sigue en `--release 8`: sin
  `var` ni métodos `final` de `Thread` sobrescritos. El editor vigila el
  directorio del `.ui.json` con `AssetWatcher` (debounce 300 ms) y reenvía
  `LOAD`. El renderer crea el viewport según `viewport.type` y acepta
  `DEBUGLINES`. shortcut: el `AssetWatcher` del panel no se cierra al
  desacoplar el editor (hilo daemon); cerrar en `dispose` de `UiEditor`.
- **D-10 · Fase 3 (2026-12-27)**: deshacer vía `UndoManager.undoableActionPerformed`
  con `DocumentUndoableAction` (snapshots antes/después del documento; el
  tope de 200 pasos lo impone el propio UndoManager). `EditorState.mutate`
  centraliza cada comando y notifica por `EditHook`. Drag & drop con
  sabores propios (`UiDrag`); la suelta en el lienzo reenvía un clic
  sintético y añade el nodo al actor que responde `SELECT`. `TESTMODE`
  en el renderer suprime los eventos de selección. `UiParser.parseNode` /
  `UiSerializer.serializeNode` para el portapapeles de nodos.
- **D-09 · Fase 2 (2026-12-27)**: protocolo renderer v2 — byte 1 = fotograma,
  byte 2 = evento (SELECT/ERROR); comando `LOAD <n>` + n bytes de JSON.
  `Stage.hit` no distingue widgets de sus actores internos (devuelve la
  Label de un TextButton): hit-test recursivo propio con
  `screenToLocalCoordinates` + bounds manuales, parando en el primer actor
  con id de pantalla. `FileEditorProvider` en 2026.3 solo exige `accept`,
  `createEditor`, `getEditorTypeId` y `getPolicy`
  (`PLACE_BEFORE_DEFAULT_EDITOR`); `Messages.showInputDialog` no admite valor
  inicial. Recursos lee el JSON de la skin sin contexto GL.

## Bloque E (1.1)

- **E1 Animaciones**: formato v3 (`animations` por nodo) + `AnimationApplier`
  sobre Actions de Scene2D; el botón "▶ Animaciones" reenvía `PLAY` y el
  renderer reconstruye la pantalla para reiniciar las Actions.
- **E2 Flujo**: la navegación se declara con la prop `goto` en los botones;
  `UiFlow` escanea `assets/ui/*.ui.json` y `FlowMapDialog` la dibuja.
- **E3 Widgets propios**: `WidgetRegistry.register` + manifiesto
  `assets/gdxstudio/widgets.json` (`CustomWidgets`); la vista previa muestra
  un marcador `[Tipo]` cuando el juego no tiene la clase registrada.
- **E4 VisUI diferido**: VisUI no está en Maven Central (404) y JitPack
  exige token (401, verificado 2026-12-28). El mecanismo de E3 ya permite
  que un juego con VisUI en su classpath registre sus tipos y el editor los
  acepte vía `widgets.json`. Reabrir cuando haya fuente pública.
- **E5 Skin básica**: `SkinOverride` (`assets/gdxstudio/skin.json`: colores
  hex + tamaño de fuente) consumido por `RendererMain.buildSkin` y editable
  con el diálogo "Skin…" del editor.
