# GdxStudio: diseño y especificaciones

Documento de trabajo para el agente Hermes · 27 de diciembre de 2026 · Plataforma: Fedora 45 (x86\_64)

## 1. Instrucciones para el agente

Vas a construir GdxStudio, un IDE completo para libGDX sobre IntelliJ IDEA. Este documento es la fuente de verdad.

- Trabaja por fases (sección 10), en orden. No empieces una fase sin que la anterior cumpla sus criterios de aceptación.
- Antes de la fase 0, comprueba las versiones estables de cada dependencia, fíjalas en `gradle/libs.versions.toml` y anótalas en `DECISIONS.md`.
- No inventes APIs. Verifícalas en el código fuente o el javadoc de la versión fijada.
- Haz commits pequeños y ejecuta `./gradlew build` antes de cada uno.
- Al cerrar cada fase, entrega un resumen, cómo probarlo y las limitaciones conocidas, y espera aprobación.
- Pregunta antes de cambiar la arquitectura o el formato de archivo, o de instalar paquetes con `sudo`.

## 2. Objetivo y alcance

**Problema:** montar interfaces de Scene2D a base de código es lento y no permite ver el resultado mientras se trabaja.

**Solución:** un único programa para todo el desarrollo: crear el proyecto, programar, diseñar la interfaz, ejecutar, depurar y empaquetar. GdxStudio es IntelliJ IDEA con un plugin propio que añade todo lo específico de libGDX. El editor de código, el depurador, Git y la terminal los aporta IDEA y no se reimplementan.

| Dentro de la versión 1 | Fuera de la versión 1 |
| --- | --- |
| Asistente de proyecto nuevo | Editor de código o depurador propios |
| Editor visual de Scene2D.UI | Editor de niveles, mapas o partículas |
| Vista previa en varias resoluciones | Creación y edición de Skins |
| Librería runtime y recarga en caliente | VisUI y widgets propios |
| Ejecutar, depurar y empaquetar | Objetivos HTML/GWT e iOS |
| Gestión de assets y atlas | Versiones para Windows o macOS |

## 3. Stack técnico

- **Base:** IntelliJ IDEA 2026.3 y IntelliJ Platform Gradle Plugin 2.x.
- **Lenguaje:** Java, compilado con OpenJDK 25 (`java-25-openjdk-devel`).
- **Build:** Gradle 9.1 o superior, con wrapper y Kotlin DSL.
- **Motor:** libGDX 1.14.2 con backend LWJGL3.
- **Interfaz:** componentes Swing de la plataforma IntelliJ (tool windows y editor propio para `.ui.json`).
- **Lienzo:** un proceso aparte dibuja el diseño con Scene2D fuera de pantalla y envía los fotogramas al panel por memoria compartida. La entrada y los comandos viajan por un socket local.
- **Serialización y pruebas:** `Json` de libGDX y JUnit.

## 4. Arquitectura

Cuatro módulos Gradle y un juego de ejemplo:

| Módulo | Contenido | Dependencias |
| --- | --- | --- |
| `runtime` | Modelo, formato, construcción de actores, recarga. Compilado con `--release 8` | libGDX core |
| `plugin` | Editor visual, inspector, asistente, acciones de ejecución y assets | `runtime`, plataforma IntelliJ |
| `renderer` | Proceso que dibuja la vista previa | `runtime`, LWJGL3 |
| `export` | Generador de código Java | `runtime` |
| `sample` | Juego mínimo de prueba de integración | `runtime` |

Reglas de diseño:

- El documento en memoria es un árbol de nodos independiente de los actores de Scene2D.
- Toda modificación es un comando integrado en el deshacer de IDEA.
- Un registro único describe cada widget: propiedades, valores por defecto, hijos permitidos y fábrica.
- Si el proceso `renderer` falla, el IDE sigue funcionando y lo reinicia.
- Los cambios de archivos se aplican en el hilo de OpenGL con `Gdx.app.postRunnable`.

## 5. Formato de archivo `.ui.json`

Es el origen de cada pantalla. Debe ser legible, estable al guardar (mismo orden de claves) y versionado.

```json
{
  "version": 1,
  "viewport": { "type": "extend", "width": 1280, "height": 720 },
  "skin": "ui/uiskin.json",
  "root": {
    "type": "Table",
    "id": "root",
    "props": { "fillParent": true },
    "rows": [
      [ { "type": "Label", "id": "title", "props": { "text": "Mi juego" },
          "cell": { "padBottom": 32 } } ],
      [ { "type": "TextButton", "id": "play", "props": { "text": "Jugar" },
          "cell": { "width": 240, "height": 64 } } ]
    ]
  }
}
```

- Los `id` son únicos dentro de la pantalla y son el único enlace con el código del juego.
- Las rutas son relativas a la carpeta de assets del proyecto.
- Solo se guardan las propiedades que difieren del valor por defecto.
- Los campos desconocidos se conservan al volver a guardar.
- Un cambio incompatible sube `version` e incluye una migración.

## 6. Requisitos funcionales

### Proyecto

- RF-01: abrir la carpeta de un proyecto libGDX y localizar su carpeta `assets`, con opción de elegirla a mano.
- RF-02: guardar la configuración en `gdxstudio.json` en la raíz del proyecto.
- RF-03: crear, duplicar, renombrar y borrar pantallas, con confirmación al borrar.

### Paneles

- RF-04: **Paleta** con Table, Stack, Container, ScrollPane, SplitPane, Window, Label, TextButton, ImageButton, Image, CheckBox, TextField, TextArea, Slider, ProgressBar, SelectBox y List.
- RF-05: **Jerarquía** en árbol, con arrastrar y soltar para reordenar y cambiar de padre.
- RF-06: **Inspector** con las propiedades del widget y, por separado, las de su celda (size, pad, space, expand, fill, align, colspan).
- RF-07: **Recursos** con los estilos, drawables y fuentes de la Skin cargada.
- RF-08: **Consola** con errores y avisos; al pulsar uno se selecciona el nodo afectado.

### Lienzo

- RF-09: seleccionar con clic, mover la vista y hacer zoom.
- RF-10: arrastrar widgets desde la paleta. Dentro de una Table, mostrar dónde se insertará: celda, fila nueva o columna. No usar posiciones absolutas salvo en contenedores que las admitan.
- RF-11: activar las líneas de depuración de Scene2D.
- RF-12: resoluciones predefinidas (16:9, 19.5:9, 4:3, vertical y personalizada) y los viewports `Fit`, `Extend`, `Screen` y `Stretch`.
- RF-13: **modo prueba**, en el que los widgets reaccionan a la entrada sin modificar el documento.

### Edición

- RF-14: deshacer y rehacer, con un mínimo de 200 pasos.
- RF-15: copiar, cortar, pegar y duplicar, regenerando los `id` repetidos.
- RF-16: atajos habituales (Ctrl+S, Ctrl+Z, Ctrl+Mayús+Z, Ctrl+C, Ctrl+V, Ctrl+D, Supr).
- RF-17: autoguardado de recuperación cada 60 segundos en un archivo aparte.

### Recarga y exportación

- RF-18: recargar Skin, atlas, fuentes e imágenes cuando cambien en disco.
- RF-19: el juego en ejecución recarga la pantalla al guardarla.
- RF-20: exportar a una clase Java con un campo por cada `id`, marcada como generada y que nunca sobrescriba archivos escritos a mano.

### Proyecto nuevo

- RF-21: asistente en IDEA que genera un proyecto Gradle con módulos `core`, `lwjgl3` y `android`, tomando como referencia gdx-liftoff.
- RF-22: el proyecto generado compila y se ejecuta sin editar nada.

### Código

- RF-23: completado y navegación de los `id` de pantalla en `find(...)`, con aviso si no existen.
- RF-24: renombrar un `id` actualiza sus referencias en Java.
- RF-25: plantillas para `ApplicationListener`, `Screen` y actores.

### Ejecutar, depurar y empaquetar

- RF-26: configuraciones de ejecución y depuración de escritorio creadas automáticamente.
- RF-27: instalar y depurar en Android mediante el plugin Android de JetBrains y el SDK de Android.
- RF-28: generar desde un menú el JAR o la distribución de escritorio y el APK o AAB firmado.

### Assets

- RF-29: panel de assets con vista previa de imágenes, fuentes y sonidos.
- RF-30: empaquetar atlas con `TexturePacker` al cambiar las imágenes de origen.

## 7. API de la librería runtime

Uso esperado en el juego:

```java
UiScreen menu = UiLoader.load(Gdx.files.internal("ui/menu.ui.json"), skin);
stage.addActor(menu.root());

menu.onReload(ui -> {
    TextButton play = ui.find("play", TextButton.class);
    play.addListener(new ClickListener() {
        @Override
        public void clicked(InputEvent event, float x, float y) {
            startGame();
        }
    });
});
menu.enableHotReload(debug);
```

- `onReload` se ejecuta al cargar y después de cada recarga, para volver a enlazar los listeners.
- `find` lanza un error claro si el `id` no existe o el tipo no coincide.
- Si el archivo tiene un error, se conserva la última versión válida y se registra el fallo.
- La recarga está desactivada por defecto y solo actúa en escritorio.

## 8. Requisitos no funcionales

- Un cambio en el inspector se ve en menos de 100 ms.
- La recarga tras guardar tarda menos de 500 ms.
- 60 FPS con una pantalla de 500 nodos.
- El plugin no bloquea el hilo de interfaz de IDEA.
- Ningún error de un recurso o un archivo cierra el IDE.
- El guardado es atómico.
- Funciona sin conexión una vez descargadas las dependencias.

## 9. Entornos: Ubuntu Server y Fedora 45

- Dependencias de partida: `sudo dnf install java-25-openjdk-devel git`, IntelliJ IDEA y el SDK de Android.
- Probar IDEA y la vista previa en una sesión Wayland. Si la ventana oculta de GLFW falla, usar XWayland para `renderer` y documentarlo.
- Comprobar el escalado fraccional: nitidez y coordenadas del ratón.
- Entregar el plugin como ZIP instalable y un script que compruebe las dependencias.

### Entorno del agente (Ubuntu Server)

La lista anterior es del equipo de destino, con Fedora 45. Hermes desarrolla en un mini PC con Ubuntu Server, sin escritorio.

- Antes de la fase 0, anotar en `DECISIONS.md` la versión de Ubuntu, la arquitectura, la RAM y el disco libre.
- Instalar JDK 25, Git, Xvfb y los controladores Mesa (`xvfb`, `libgl1-mesa-dri`). Si el JDK 25 no está en los repositorios, usar Eclipse Temurin.
- Instalar el SDK de Android por línea de comandos para compilar el APK.
- Las pruebas gráficas se ejecutan con `xvfb-run` y renderizado por software.
- Esas pruebas no validan Wayland, GPU, escalado ni rendimiento. No dar esos criterios por cumplidos desde Ubuntu.
- Entregar cada fase en un repositorio Git, con el ZIP del plugin y una lista de comprobación para probar en Fedora.
- El usuario hace las pruebas en Fedora y en el dispositivo Android, y devuelve los registros de error.
- El código y los scripts no pueden depender de rutas ni paquetes propios de Ubuntu.

## 10. Plan por fases

| Fase | Entrega | Criterio de aceptación |
| --- | --- | --- |
| 0. Prueba técnica | Plugin con un panel que muestra un Stage del proceso `renderer` | En Fedora 45, un botón responde al clic con zoom y escalado |
| 1. Runtime | Formato, registro, cargador y `sample` | Guardar y volver a cargar produce el mismo archivo |
| 2. Editor mínimo | Jerarquía, inspector, lienzo, guardar | Se crea un menú principal sin escribir JSON |
| 3. Edición cómoda | Arrastrar y soltar, deshacer, resoluciones | Cada comando tiene pruebas |
| 4. Tiempo real | Recarga de recursos y en el juego | Guardar actualiza el juego abierto |
| 5. Flujo completo | Asistente, ejecución, depuración, assets | De proyecto nuevo a juego depurándose sin salir del IDE |
| 6. Cierre | Integración con código, Android, exportación, empaquetado | El APK se instala en un dispositivo y el plugin se instala en un IDEA limpio |
| 1.2-1. Editor de mapas | Editor `.tmx` ortogonal sin pérdidas (DOM), herramientas, autotiles | Un mapa creado aquí se abre en Tiled y viceversa sin pérdidas |
| 1.2-2. Mundo y eventos | `rpg-runtime`: rejilla, eventos, diálogos con condiciones, probar desde el mapa | Dos mapas conectados, NPC que entrega un objeto una sola vez, puerta con requisito |
| 1.2-3. Datos y combate | `RpgTables` con validación, `Battle` por turnos, `SaveData` con versión, ejemplo pueblo+ruta | Juego de ejemplo jugable de principio a fin |

La fase 0 es eliminatoria: si la vista previa por proceso aparte no alcanza fluidez suficiente, detente y propón una alternativa.

## 11. Pruebas y definición de terminado

- Pruebas unitarias del modelo, la serialización, las migraciones y los comandos.
- Pruebas de carga con archivos dañados, recursos ausentes e `id` duplicados.
- Lista de comprobación manual por fase para arrastrar y soltar, Wayland y escalado.
- Terminado significa: criterios cumplidos, `./gradlew build` sin errores, README actualizado y decisiones anotadas en `DECISIONS.md`.
