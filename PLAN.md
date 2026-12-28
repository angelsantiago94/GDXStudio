# Plan de ejecución — GdxStudio

Fuente de verdad: `docs/DESIGN.md`. Reglas: una fase no empieza sin la
aceptación de la anterior; `./gradlew build` antes de cada commit; al cerrar
cada fase, resumen + cómo probarlo + limitaciones, y se espera aprobación.
El código no depende de rutas ni paquetes de Ubuntu (entorno Fedora 45).

## Estado

| Fase | Entrega | Criterio de aceptación | Estado |
|---|---|---|---|
| 0 · Prueba técnica | Plugin con panel que muestra un Stage del proceso `renderer` | En Fedora 45, un botón responde al clic con zoom y escalado | ✅ Compilado + smoke test en Xvfb; falta validación en Fedora |
| 1 · Runtime | Formato, registro, cargador y `sample` | Guardar y volver a cargar produce el mismo archivo | ⏳ |
| 2 · Editor mínimo | Jerarquía, inspector, lienzo, guardar | Se crea un menú principal sin escribir JSON | ⏳ |
| 3 · Edición cómoda | Arrastrar y soltar, deshacer, resoluciones | Cada comando tiene pruebas | ⏳ |
| 4 · Tiempo real | Recarga de recursos y en el juego | Guardar actualiza el juego abierto | ⏳ |
| 5 · Flujo completo | Asistente, ejecución, depuración, assets | De proyecto nuevo a juego depurándose sin salir del IDE | ⏳ |
| 6 · Cierre | Integración con código, Android, exportación, empaquetado | APK en dispositivo y plugin en IDEA limpio | ⏳ |

## Prerrequisitos (antes de la fase 0)

1. ✅ Con red (vía workaround DNS): fijadas en `gradle/libs.versions.toml`
   IntelliJ Platform Gradle Plugin 2.20.1 y IDEA 2026.3.2 (build 263.9005.84);
   anotado en `DECISIONS.md` (D-02). Queda generar el wrapper 9.9.4.
2. Instalar Xvfb + Mesa (`xvfb`, `libgl1-mesa-dri`) y exportar
   `JAVA_HOME=~/.hermes/tools/jdk25` y `ANDROID_HOME=~/Android/Sdk`.
3. Scaffold: `settings.gradle.kts` + 4 módulos Gradle (`runtime`, `plugin`,
   `renderer`, `export`) + `sample`; `runtime` compilado con `--release 8`.

## Fase 0 — Prueba técnica (eliminatoria)

- Mínimo viable: `renderer` (LWJGL3, ventana oculta) dibuja un Stage con un
  botón; fotogramas al panel del plugin por memoria compartida; entrada y
  comandos por socket local; clic responde, zoom y escalado fraccional.
- Si no alcanza fluidez suficiente: **parar** y proponer alternativa (p. ej.
  render en el EDT con LWJGL embebido) antes de seguir. No construir fases
  superiores sobre un canal no validado.
- Entrega: ZIP del plugin + checklist Fedora (Wayland/XWayland, escalado).

## Fases 1–2 — Runtime y editor mínimo

- Fase 1: **hecha** (compilada, 11 tests en verde). Modelo árbol de nodos
  independiente de Scene2D, registro único de widgets (propiedades/defaults/
  hijos permitidos/fábrica), serialización `.ui.json` estable y versionada,
  `UiLoader`/`UiScreen`/`find`/`onReload` (§7), `sample`. `enableHotReload`
  queda como flag sin efecto hasta la fase 4. Tests: round-trip idempotente,
  archivos dañados, `id` duplicados, defaults omitidos, campos desconocidos
  conservados. Pendiente: ejecutar `sample` bajo Xvfb y validación en Fedora.
- Fase 2: **hecha** (compilada, 8 tests de plugin en verde, canal LOAD/SELECT
  validado bajo Xvfb). Editor `.ui.json` con Paleta, Jerarquía, Inspector
  (props + celda), Consola y Recursos (skin leída sin GL); lienzo sobre el
  renderer con selección por clic y resalte; guardado atómico + recuperación
  cada 60 s; `gdxstudio.json` y gestión de pantallas (crear/duplicar/
  renombrar/eliminar). Pendiente: abrir el editor en un IDEA real (Fedora).

## Fases 3–4 — Edición y tiempo real

- Fase 3: **hecha** (compilada, 10 tests de comandos en verde, TESTMODE
  validado bajo Xvfb). Drag & drop paleta→jerarquía y paleta→lienzo
  (vía hit-test del renderer), mover nodos en la jerarquía, deshacer de
  IDEA (snapshots antes/después, `DocumentUndoableAction`), copiar/cortar/
  pegar/duplicar con regeneración de `id`, resoluciones presets y modo
  prueba (clic sin selección). Pendiente: arrastrar en IDEA real.
- Fase 4: **hecha** (32/32 tests, hot-reload validado bajo Xvfb: editar el
  `.ui.json` recarga la pantalla en vivo). Hot-reload real en el runtime
  (`UiScreen.Watcher` + `postRunnable`, solo escritorio, conserva la última
  versión válida, recarga Skin desde fichero), `AssetWatcher` en el editor
  (Skin/atlas/fuentes/imágenes → refresca la vista previa), viewports
  Fit/Extend/Screen/Stretch (RF-12) y líneas de depuración (RF-11).
  Pendiente: recarga en IDEA real y validación en Fedora.

## Fases 5–6 — Flujo completo y cierre

- Fase 5: asistente de proyecto nuevo (referencia gdx-liftoff: `core`,
  `lwjgl3`, `android`), run/debug de escritorio, panel de assets y
  `TexturePacker`. RF-20…RF-22, RF-26, RF-29, RF-30.
  ✅ Cerrada (commit e741383): plantillas Gradle 9.9.4 + AGP 9.5.3 +
  Java 25 verificadas de principio a fin (APK + `:lwjgl3:run` bajo
  Xvfb); exportar a Java, run config XML, vista previa de assets y
  TexturePacker con tests (37 en verde).
- Fase 6: completado/navegación de `id`, renombrado, plantillas, Android
  (instalar/depurar, APK/AAB firmado), exportación a Java generada, ZIP
  instalable + script de comprobación de dependencias. RF-23…RF-25, RF-27,
  RF-28.
  ✅ Cerrada: `IdIndex`/`IdRenamer` con tests (renombrado en .ui.json y
  `find("id")` Java), plantillas ApplicationListener/Screen/Actor,
  acciones de Gradle (`:android:installDebug`, `:lwjgl3:distZip`,
  `:android:assembleRelease`), ZIP `plugin-0.1.0.zip` verificado y
  `scripts/check-deps.sh`. 43 tests en verde.

## Definición de terminado (por fase)

Criterios cumplidos · `./gradlew build` sin errores · tests en verde ·
README actualizado · `DECISIONS.md` anotado · ZIP del plugin + checklist
Fedora entregado para validación en Fedora 45 / dispositivo Android.
