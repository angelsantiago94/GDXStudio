# GdxStudio — Guía de usuario

Guía completa para crear, diseñar y empaquetar juegos con libGDX usando el
plugin de GdxStudio en IntelliJ IDEA. Si algo de esta guía difiere del
comportamiento real del plugin, prevalece el código; abre un issue en el
repositorio.

---

## 1. Qué es GdxStudio

GdxStudio es un plugin de IntelliJ IDEA que añade todo lo específico de
libGDX sin reimplementar nada que IDEA ya hace:

| GdxStudio aporta | IDEA ya aporta |
| --- | --- |
| Asistente de proyecto nuevo (core + lwjgl3 + android) | Editor de código, depurador, Git, terminal |
| Editor visual de pantallas `.ui.json` (Scene2D.UI) | Refactorización, autocompletado |
| Vista previa en un proceso aparte, con recarga en caliente | Gestor de proyectos y Gradle |
| Ejecutar, empaquetar y firmar Android | — |
| Gestión de assets y empaquetado de atlas | — |

**Versiones fijadas** (no las cambies a mano sin actualizar
`gradle/libs.versions.toml` y `DECISIONS.md`):

| Componente | Versión |
| --- | --- |
| IntelliJ IDEA | 2026.3.2 |
| Java (JDK) | 25 (Temurin) |
| Gradle (proyecto generado) | 9.9.4 |
| Android Gradle Plugin | 9.5.3 |
| libGDX | 1.14.2 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 21 |

---

## 2. Requisitos e instalación

### 2.1 Requisitos

- **IntelliJ IDEA 2026.3** (Community o Ultimate).
- **JDK 25** en el sistema (por ejemplo, Temurin 25). IDEA debe usarlo como
  JDK del proyecto; el plugin no funciona con JDK 21.
- **Android SDK** (solo si vas a compilar para Android): `platforms;android-36`,
  `build-tools;36.0.0` y `platform-tools`. Define `ANDROID_HOME` o
  `sdk.dir` en `local.properties`.
- Una conexión a Internet para la primera sincronización de Gradle.

### 2.2 Instalar el plugin

1. Compila el plugin desde el repositorio de GdxStudio:

   ```bash
   export JAVA_HOME=/ruta/a/jdk-25
   ./gradlew build
   ```

2. El ZIP instalable queda en `plugin/build/distributions/GdxStudio-*.zip`.
3. En IDEA: **Settings → Plugins → ⚙ → Install Plugin from Disk…** y elige
   ese ZIP. Reinicia IDEA.

### 2.3 Comprobar el entorno

En el proyecto, ejecuta la acción **Tools → GdxStudio → Comprobar dependencias**
(`scripts/check-deps.sh`): valida Java, Android SDK y wrapper de Gradle y
reporta qué falta.

---

## 3. Crear un proyecto nuevo

1. **File → New → Project from Template → GdxStudio** (o la acción
   *New GdxStudio Project* del menú Tools).
2. Introduce:
   - **Nombre** del juego.
   - **Paquete** base (por ejemplo, `com.ejemplo.miJuego`).
   - **Carpeta** de destino.
3. El asistente genera la estructura completa y sincroniza Gradle.

### 3.1 Estructura generada

```
MiJuego/
├── settings.gradle            # módulos: core, lwjgl3, android
├── build.gradle               # AGP 9.5.3, Java 25
├── gradle.properties
├── gradlew / gradle/          # wrapper Gradle 9.9.4
├── core/                      # código del juego (Java 25)
│   └── src/main/java/<paquete>/Main.java
├── lwjgl3/                    # lanzador de escritorio
│   └── src/main/java/<paquete>/DesktopLauncher.java
├── android/                   # objetivo Android
│   ├── build.gradle
│   └── src/main/java/<paquete>/AndroidLauncher.java
└── assets/
    └── ui/menu.ui.json        # primera pantalla
```

El `Main.java` generado carga `ui/menu.ui.json` con el runtime de GdxStudio;
al arrancar verás el log **`Menú cargado`**.

### 3.2 Primer arranque

1. El asistente crea la configuración de ejecución **Desktop**
   (`.idea/runConfigurations/Desktop.xml`).
2. Pulsa **Run** ▶. Debe aparecer la ventana del juego con el menú.

> Si el arranque falla con errores de compilación, casi siempre es porque
> IDEA usa un JDK distinto de 25: **Settings → Build Tools → Gradle →
> Gradle JVM** → selecciona el JDK 25.

---

## 4. El editor de pantallas `.ui.json`

Abre cualquier `assets/ui/*.ui.json`: se abre en el editor visual de
GdxStudio (no en el editor de texto). El editor tiene cuatro zonas:

```
┌──────────┬──────────────────────────────┬──────────────┐
│ Paleta   │        Lienzo                │  Inspector   │
│ (widgets)│   (vista previa real)        │  (propiedades)│
├──────────┴──────────────────────────────┴──────────────┤
│ Jerarquía de nodos                                       │
└──────────────────────────────────────────────────────────┘
```

### 4.1 Paleta

Arrastra un widget (Label, TextButton, Table, Image, Slider…) al lienzo o
haz clic para añadirlo al nodo seleccionado. Los widgets disponibles son los
del registro del runtime: Label, TextButton, TextField, TextArea, CheckBox,
Image, ImageButton, Table, ScrollPane, Stack, SplitPane, Window, ProgressBar,
Slider, SelectBox, List y Container.

### 4.2 Lienzo

- Muestra la pantalla **tal como se verá en el juego**: un proceso aparte
  (`renderer`) dibuja con Scene2D y envía los fotogramas al editor.
- **Clic** en un widget para seleccionarlo; **arrastrar** para moverlo
  (ajusta las celdas de la Table); **rueda del ratón** para zoom.
- Al editar, la vista previa se **recarga en caliente** (sin reiniciar):
  el editor envía el JSON con un pequeño retardo de 150 ms para agrupar
  cambios.
- Si el JSON tiene un error, el renderer **conserva la última versión válida**
  y muestra un banner rojo con el mensaje; el editor avisa con archivo y nodo.
  Nunca pierdes la pantalla anterior por un error transitorio.

### 4.3 Inspector

Muestra y edita las propiedades del nodo seleccionado:

- **Propiedades del widget**: texto, estilos, valores por defecto de cada
  tipo (ver §6).
- **Celda** (si el padre es una Table): `colspan`, `rowspan`, `pad`,
  `expandX/Y`, `align`, `fill`…
- **Animaciones**: lista de animaciones declaradas (ver §11), con añadir y
  quitar.
- **Id**: renombrarlo con **Renombrar id…** actualiza también todas las
  referencias (el índice de ids es único por pantalla).

### 4.4 Jerarquía y guardado

- El árbol de jerarquía permite seleccionar y reordenar nodos.
- **Ctrl+Z / Ctrl+Y** deshacen y rehacen. El guardado es **atómico**: escribe
  un fichero temporal y lo renombra, así que nunca queda un `.ui.json` a
  medias.

---

## 5. El formato `.ui.json`

Ejemplo mínimo (el menú generado):

```json
{
  "version": 1,
  "viewport": { "type": "fit", "width": 1280, "height": 720 },
  "root": {
    "type": "Table", "id": "root",
    "props": { "fillParent": true },
    "rows": [
      [ { "type": "Label", "id": "title", "props": { "text": "Mi juego" } } ],
      [ { "type": "TextButton", "id": "play", "props": { "text": "Jugar" } } ]
    ]
  }
}
```

Reglas:

- **`version`**: el formato actual es **3**. Los documentos v1 y v2 se
  migran automáticamente al abrirse y se reescriben como v3 al guardar.
  Cada subida de versión incluye una migración probada; las pantallas
  existentes siguen abriéndose.
- **`viewport`**: `type` (`fit`, `stretch`, `fill`, `extend`…), `width`,
  `height`. La vista previa respeta este viewport.
- **`root`**: el nodo raíz. Normalmente una `Table` con `fillParent: true`.
- **Nodos**: `type`, `id` (único por pantalla), `props`, y `rows` (Table) o
  `children` (contenedores). Una Table usa `rows`, no `children`.
- **Props desconocidas** se conservan al reescribir el fichero; el runtime
  ignora las que no entiende. La excepción es `goto` (§12), que el editor
  interpreta para el mapa de flujo.

Errores de parseo frecuentes (el editor los muestra con el nodo implicado):

- Tipo de widget desconocido.
- `id` duplicado.
- `rows` fuera de una Table, o `children` en una Table.
- Una Table con `children` en lugar de `rows`.
- Propiedad de celda desconocida.

---

## 6. Widgets y propiedades

El registro (`WidgetRegistry`) define qué props acepta cada widget. Las más
usadas:

| Widget | Props destacadas |
| --- | --- |
| Label | `text`, `fontColor` |
| TextButton | `text` |
| TextField | `text`, `messageText`, `maxLength` |
| TextArea | `text` |
| CheckBox | `text`, `checked` |
| Image | `name` (drawable de la skin), `width`, `height` |
| ImageButton | `name` |
| Table | `fillParent`, `debug` |
| ScrollPane | `widget` (hijo único) |
| Stack | `children` |
| SplitPane | `first`, `second`, `split` |
| Window | `title` |
| ProgressBar | `value`, `min`, `max` |
| Slider | `value`, `min`, `max` |
| SelectBox | `items` (array), `selectedIndex` |
| List | `items` (array) |

Props globales (cualquier widget): `visible` y `draggable`. Con
`"draggable": true` el actor se puede arrastrar con el puntero
(`DragActor`); las zonas de drop se resuelven en código con
`UiScreen.find(id, ...)`. No usar dentro de `Table`: el layout
reposiciona el actor.

> shortcut: los valores `min`/`max` de Slider y ProgressBar se aplican en la
> fábrica del widget; si cambias `value` fuera de rango, se recorta al
> construir.

---

## 7. Componentes reutilizables

Un componente es una sub-pantalla reutilizable declarada en `components` y
usada con `component` en un nodo:

```json
{
  "version": 3,
  "components": [
    { "name": "botonMenu", "root": { "type": "TextButton", "id": "btn",
        "props": { "text": "Volver" } } }
  ],
  "root": { "type": "Table", "id": "root", "rows": [
    [ { "component": "botonMenu", "id": "btnVolver" } ]
  ] }
}
```

- La expansión ocurre al cargar (no en el modelo del editor), con detección
  de ciclos: un componente que se incluye a sí mismo produce un error claro.
- El `id` de la instancia se usa como prefijo para evitar colisiones con el
  árbol interno del componente.

---

## 8. Internacionalización (i18n)

Declara textos con `@clave` y un bloque `i18n`:

```json
{
  "version": 3,
  "i18n": {
    "bundle": "ui",
    "defaultLocale": "es",
    "locales": {
      "es": { "play": "Jugar" },
      "en": { "play": "Play" }
    }
  },
  "root": { "type": "Table", "id": "root", "rows": [
    [ { "type": "TextButton", "id": "play", "props": { "text": "@play" } } ]
  ] }
}
```

- Si un locale no tiene una clave, se usa el texto del locale por defecto.
- En el editor, el desplegable **Idioma** de la barra de herramientas cambia
  la vista previa al instante (comando `LOCALE` al renderer).
- Las claves sin traducción en ningún locale se marcan como faltantes en la
  revisión (§15).

---

## 9. Variantes por orientación

Un nodo puede definir ajustes distintos para retrato y paisaje:

```json
{ "type": "Table", "id": "root", "orientation": {
    "portrait":  { "props": { "pad": 16 } },
    "landscape": { "props": { "pad": 32 } } } }
```

- El modo `auto` deriva la orientación del tamaño de la ventana.
- En el editor, el desplegable **Orientación** fuerza `portrait`,
  `landscape` o `auto` en la vista previa.

---

## 10. Animaciones (formato v3)

Cada nodo puede declarar animaciones de Scene2D:

```json
{ "type": "Label", "id": "title", "props": { "text": "Hola" },
  "animations": [
    { "type": "fadeIn", "duration": 0.8 },
    { "type": "moveBy", "duration": 1.0, "delay": 0.2,
      "params": { "dx": 40, "dy": -20 } }
  ] }
```

Tipos soportados: `fadeIn`, `fadeOut`, `moveBy`, `moveTo`, `scaleTo`,
`rotateTo`. Campos: `duration` (segundos), `delay` opcional y `params`
(`dx`, `dy`, `x`, `y`, `scaleX`, `scaleY`, `rotation`).

- En el inspector, la sección **Animaciones** añade y quita animaciones del
  nodo seleccionado.
- El botón **▶ Animaciones** de la barra de herramientas las reproduce en la
  vista previa (el renderer reconstruye la pantalla para reiniciar las
  Actions).

> shortcut: no hay línea de tiempo visual; las animaciones se declaran en el
> inspector o a mano en el JSON. Mejorar cuando se necesite edición visual
> de secuencias.

---

## 11. Flujo de pantallas

La navegación se declara con la prop `goto` en los botones:

```json
{ "type": "TextButton", "id": "play",
  "props": { "text": "Jugar", "goto": "game" } }
```

- El **juego** interpreta `goto` (el runtime no navega por ti).
- El botón **Mapa de flujo** del editor escanea `assets/ui/*.ui.json`,
  dibuja las pantallas y las flechas de navegación, y marca en rojo los
  destinos que no existen.

---

## 12. Widgets propios

Si tu juego define widgets que no están en el registro:

1. Declara sus nombres en `assets/gdxstudio/widgets.json`:

   ```json
   { "types": ["MiBoton", "PanelInventario"] }
   ```

2. El editor acepta esos tipos y la vista previa los muestra como marcadores
   `[Tipo]` (el proceso de vista previa no tiene tus clases).
3. En el juego, regístralos antes de cargar pantallas:

   ```java
   WidgetRegistry.register(new WidgetDef("MiBoton", ChildRule.LEAF,
       (node, h) -> new MiBoton(h.skin())));
   ```

> shortcut: los widgets propios no se ven renderizados en la vista previa;
> solo se ven como marcadores. Renderizarlos de verdad exigiría cargar las
> clases del juego en el proceso renderer.

---

## 13. Skin de la vista previa

El renderer genera su skin en código; puedes personalizar colores y tamaño
de fuente con `assets/gdxstudio/skin.json`:

```json
{
  "fontColor": "#1a1a26",
  "buttonUp": "#d9d9eb",
  "buttonDown": "#8c8ca6",
  "fontSize": 24
}
```

- El botón **Skin…** del editor abre un diálogo para editar estos valores
  (valida el formato `#rrggbb` antes de guardar).
- Los cambios se aplican al reiniciar la vista previa (el renderer lee el
  fichero al construir la skin).

> shortcut: solo cubre colores de texto/botón y tamaño de fuente. Editar
> estilos completos de Skin (drawables, fuentes por estilo) queda fuera.

---

## 14. Plantillas

### 14.1 Plantillas de pantalla

El botón **Desde plantilla…** crea una pantalla nueva a partir de:

`main-menu`, `pause`, `settings`, `hud` y `dialog` (en
`templates/ui/*.ui.json`).

### 14.2 Plantillas de código

**Tools → GdxStudio → New from Template…** genera en
`core/src/main/java/<paquete>/` una clase `ApplicationListener`, `Screen` o
`Actor`, sustituyendo `{{package}}` y `{{className}}`.

---

## 15. Herramientas de calidad

Disponibles en la barra de herramientas del editor y en el menú Tools:

| Herramienta | Qué hace |
| --- | --- |
| **Zonas seguras** | Dibuja el overlay de muesca y el indicador inferior en la vista previa (comando `SAFEAREA`). |
| **Datos de prueba** | Rellena textos largos, listas de ejemplo y barras al 65% **solo en la vista previa** (comando `TESTDATA`), sin tocar el JSON. |
| **Vista múltiple** | Abre tres vistas con resoluciones propias de la misma pantalla. |
| **Capturas en lote** | Genera un PNG por pantalla/resolución/idioma (`<pantalla>_<w>x<h>[_<locale>].png`). |
| **Indicadores GL** | Muestra draw calls, texture bindings y cambios de shader en la barra de estado (comando `PROFILE`). |
| **Revisar interfaz** | Detecta botones < 44 px, textos largos sin ancho y widgets fuera del viewport; los avisos salen en la consola del editor. |
| **Pruebas visuales** | Compara un PNG capturado con la referencia píxel a píxel (tolerancia 1%). |

---

## 16. Assets y atlas

En la herramienta de recursos (**Tools → GdxStudio → Recursos** o la ventana
lateral):

- **Vista previa** de imágenes y sonidos de `assets/`.
- **Empaquetar atlas**: genera un `.atlas` + `.png` desde una carpeta de
  imágenes con TexturePacker. El empaquetador usa las natives de escritorio
  automáticamente.

---

## 17. Ejecutar y empaquetar

Acciones del menú **Tools → GdxStudio**:

| Acción | Qué ejecuta |
| --- | --- |
| **Instalar Android (debug)** | `:android:installDebug` |
| **Empaquetar escritorio** | tarea de empaquetado lwjgl3 |
| **APK de release** | `:android:assembleRelease` (firmado si hay credenciales) |
| **Capturas en lote** | ver §15 |
| **Prueba visual** | ver §15 |

Las tareas Gradle se ejecutan en segundo plano y muestran su salida en la
consola.

### 17.1 Firma de release sin secretos

1. **Tools → GdxStudio → Configurar firma…**: introduce la ruta del keystore
   y el alias. Las contraseñas se guardan en el **PasswordSafe** de IDEA
   (nunca en el repositorio); la ruta y el alias van a `local.properties`
   (excluido por el `.gitignore` generado).
2. Al empaquetar, el plugin inyecta `GDX_KEYSTORE`, `GDX_STORE_PASSWORD`,
   `GDX_KEY_ALIAS` y `GDX_KEY_PASSWORD` solo en el entorno del proceso
   Gradle. La plantilla `android/build.gradle` declara `signingConfigs`
   únicamente si esas variables existen; sin ellas, el build sigue siendo
   válido (sin firma).

> Nunca subas el keystore ni las contraseñas al repositorio.

---

## 18. Exportar a Java

El botón **Exportar a Java** del editor genera una clase `*Ui.java` en
`core/src/main/java/<paquete>/` con el árbol de widgets construido en código.
Útil para migrar una pantalla a código o como punto de partida.

---

## 19. Solución de problemas

### «Menú cargado» no aparece / fallos de compilación

- IDEA debe usar **JDK 25** (ver §3.2).
- El proyecto generado no usa catálogo de versiones: si editas
  `build.gradle`, respeta el patrón de `~/Personatro` (Groovy DSL, AGP
  9.5.3, Java 25).

### La vista previa no arranca o se queda en blanco

- El renderer es un proceso aparte con un socket solo en loopback y un
  protocolo versionado (`HELLO <versión>`). Si el plugin y el renderer no
  coinciden, verás `PROTOCOL_MISMATCH` en la consola: recompila ambos con
  `./gradlew build`.
- Si el socket se cierra, el editor reinicia el proceso automáticamente.

### Errores de DNS / «Could not resolve host» en Gradle

Si usas Tailscale, su MagicDNS puede romper la resolución de Maven Central.
Solución permanente (una vez):

```bash
sudo ln -sf /run/systemd/resolve/stub-resolv.conf /etc/resolv.conf
sudo resolvectl dns <tu-interfaz> 1.1.1.1 8.8.8.8
sudo systemctl restart systemd-resolved
```

Como alternativa temporal, `scripts/resolve-hosts.sh` genera un hosts-file
para `-Djdk.net.hosts.file` (ver `DECISIONS.md`).

### Errores de parseo al abrir una pantalla

El mensaje indica archivo, nodo y motivo (ver §5). La vista previa conserva
la última versión válida mientras corriges.

### Android: «SDK location not found»

Define `sdk.dir` en `local.properties` o `ANDROID_HOME` en el entorno.

---

## 20. Referencia rápida

| Quiero… | Hago… |
| --- | --- |
| Crear un proyecto | File → New → Project from Template → GdxStudio |
| Abrir una pantalla | Doble clic en `assets/ui/*.ui.json` |
| Añadir un widget | Arrastrar desde la paleta al lienzo |
| Editar propiedades | Inspector (derecha) |
| Probar animaciones | ▶ Animaciones |
| Ver la navegación | Mapa de flujo |
| Cambiar idioma de vista previa | Desplegable **Idioma** |
| Capturar pantallas | Tools → Capturas en lote |
| Firmar un release | Tools → Configurar firma… |
| Generar código desde una pantalla | Exportar a Java |

---

## 21. Ejemplos completos

### 21.1 Menú principal con i18n, animaciones y flujo

Objetivo: una pantalla `menu.ui.json` con título animado, botones en dos
idiomas y navegación a `game` y `settings`.

1. Crea la pantalla desde plantilla: abre `assets/ui/menu.ui.json` (ya
   generado) o usa **Desde plantilla… → main-menu**.
2. Edítala hasta este contenido:

   ```json
   {
     "version": 3,
     "viewport": { "type": "fit", "width": 1280, "height": 720 },
     "i18n": {
       "bundle": "ui",
       "defaultLocale": "es",
       "locales": {
         "es": { "title": "MI JUEGO", "play": "Jugar", "settings": "Ajustes" },
         "en": { "title": "MY GAME", "play": "Play", "settings": "Settings" }
       }
     },
     "root": {
       "type": "Table", "id": "root",
       "props": { "fillParent": true },
       "rows": [
         [ { "type": "Label", "id": "title", "props": { "text": "@title" },
             "animations": [
               { "type": "fadeIn", "duration": 0.6 },
               { "type": "moveBy", "duration": 0.8, "delay": 0.1,
                 "params": { "dx": 0, "dy": -24 } }
             ] } ],
         [ { "type": "TextButton", "id": "btnPlay",
             "props": { "text": "@play", "goto": "game" } } ],
         [ { "type": "TextButton", "id": "btnSettings",
             "props": { "text": "@settings", "goto": "settings" } } ]
       ]
     }
   }
   ```

3. Comprueba en el editor: cambia el desplegable **Idioma** a `en` (los
   textos deben cambiar al instante) y pulsa **▶ Animaciones** (el título
   aparece desvaneciéndose y bajando).
4. Pulsa **Mapa de flujo**: debe mostrar `menu → game` y `menu → settings`
   en azul (si `game.ui.json` o `settings.ui.json` no existen, en rojo).
5. En el juego, interpreta `goto` en el listener de los botones para cambiar
   de pantalla.

### 21.2 Pantalla de ajustes con datos de prueba y revisión

Objetivo: una pantalla `settings.ui.json` con sliders y checkbox, verificada
con datos de prueba y la revisión de interfaz.

1. **Desde plantilla… → settings** y añade dos `Slider` (volumen, música) y
   un `CheckBox` (vibración).
2. Activa **Datos de prueba**: las listas y textos se rellenan con contenido
   largo solo en la vista previa; el JSON no cambia.
3. Ejecuta **Revisar interfaz**: si algún botón mide menos de 44 px o un
   texto largo no tiene ancho, la consola lo reporta.
4. Genera capturas: **Capturas en lote** con resoluciones 1280×720 y
   720×1280 y locales `es` y `en` → cuatro PNG en `captures/`.
5. Compara una captura con la referencia: **Prueba visual** (tolerancia 1%).

### 21.3 Publicar un APK de release firmado

1. **Tools → GdxStudio → Configurar firma…**: ruta del keystore y alias
   (las contraseñas quedan en el PasswordSafe de IDEA).
2. **Tools → GdxStudio → APK de release**: el plugin inyecta las credenciales
   solo en el proceso Gradle y genera `android/build/outputs/apk/release/`.
3. Sin configurar la firma, el mismo comando compila sin firmar (útil para
   comprobar que el build no depende de credenciales).

### 21.4 Widget propio en el juego

1. En `assets/gdxstudio/widgets.json`, declara el tipo:

   ```json
   { "types": ["BarraVida"] }
   ```

2. En una pantalla, úsalo como cualquier widget:

   ```json
   { "type": "BarraVida", "id": "vida", "props": { "value": 80 } }
   ```

   La vista previa lo muestra como marcador `[BarraVida]`; el editor lo
   acepta porque está declarado.
3. En el juego, regístralo antes de cargar pantallas:

   ```java
   WidgetRegistry.register(new WidgetDef("BarraVida", ChildRule.LEAF,
       (node, h) -> new BarraVida(h.skin())));
   ```

## 22. Editor de mapas (`.tmx`, 1.2 Fase 1)

Los mapas se guardan en formato **`.tmx` de Tiled** (solo ortogonales): un
mapa creado en GdxStudio se abre en Tiled y en el juego, y un mapa creado en
Tiled se abre y se guarda sin pérdidas — el editor conserva los datos que no
entiende (propiedades, capas extra, formatos de datos no CSV).

- **Crear un mapa**: acción *Nuevo mapa…* (tamaño en tiles y tamaño de
  tile configurables). Al abrir un `.tmx`, aparece el editor de mapas.
- **Herramientas**: pincel, borrador, relleno, rectángulo, selección
  (copiar/pegar entre capas). La capa activa se elige en la lista de capas;
  se pueden ocultar, bloquear y reordenar capas.
- **Autotiles**: al pintar un tile marcado como autotile, el editor elige la
  variante según la máscara de vecinos (4 bits) usando el autotile del
  tileset.
- **Deshacer/rehacer** integrado en IDEA (Ctrl+Z / Ctrl+Y), como en el resto
  del IDE.

## 23. Mundo y eventos (1.2 Fase 2)

Los eventos son **objetos del mapa** con propiedades:

| Tipo | Propiedades | Efecto al interactuar |
| --- | --- | --- |
| `npc` | `dialog`, `once` | Muestra el diálogo indicado (una sola vez si `once=1`) |
| `door` | `targetMap`, `targetX`, `targetY`, `requires` | Teletransporta; si `requires` es un objeto, la puerta está cerrada sin él |
| `chest` | `item`, `once` | Da el objeto (una sola vez si `once=1`) |
| `spawn` | — | Punto de aparición |

- **Conexiones**: el editor lista las puertas de un mapa y avisa si un
  destino (`targetMap`) no existe.
- **Editor de diálogos**: acción *Editar diálogos* sobre un mapa. Formato
  JSON con líneas (`speaker`, `text` — el texto puede ser una clave `@i18n`)
  y opciones con `condition` (`has:<item>`, `not:has:<item>`) y `goto`.
- **Motor** (`rpg-runtime`, módulo opcional): `RpgEngine` mueve al jugador
  por casillas con colisiones (tiles con propiedad `blocked`), ordena el
  dibujo por Y (`RpgRenderer`) y resuelve los eventos contra `GameState`
  (variables e inventario).
- **Probar desde un punto**: acción *Probar desde el mapa…* escribe
  `assets/rpg/start.json` con el mapa y la casilla elegidos y lanza
  `:lwjgl3:run`.

## 24. Datos y combate (1.2 Fase 3)

Las tablas del juego viven en un JSON (p. ej. `assets/rpg/tables.json`) y se
cargan con `RpgTables.load(...)`:

```json
{
  "items": [ { "id": "espada", "kind": "weapon", "power": 5 } ],
  "skills": [ { "id": "tajo", "power": 15 } ],
  "enemies": [ { "id": "slime", "level": 1, "hp": 12, "atk": 4, "def": 1,
                 "exp": 100, "skills": ["tajo"] } ],
  "characters": [ { "id": "heroe", "level": 1, "hp": 30, "atk": 10, "def": 3,
                    "skills": ["tajo"], "weapon": "espada", "armor": "escudo" } ],
  "zones": [ { "id": "ruta1", "map": "ruta1", "enemies": ["slime"] } ]
}
```

`tables.validate()` devuelve las referencias rotas entre tablas (habilidad,
arma, armadura o enemigo inexistentes) — vacío significa válido.

- **Personajes**: `Character` suma el `power` de su arma (ataque) y de su
  armadura (defensa); la experiencia sube de nivel al alcanzar `nivel × 100`.
- **Combate por turnos**: `Battle` (ampliable desde Java) resuelve ataque,
  habilidad y huida (50 %); al ganar reparte la experiencia de los enemigos.
- **Guardado**: `SaveData.capture(state, party, map, x, y)` genera un JSON
  con `version` del formato, posición, variables, inventario y party;
  `fromJson` rechaza versiones distintas a la actual.

El ejemplo completo está en `plugin/src/main/resources/templates/rpg/`
(pueblo + ruta, anciano, cofre y plantilla `RpgGame.java`).

### 24.1 Ejemplo: pueblo y ruta con combate

1. Crea dos mapas (`pueblo`, `ruta1`) y una puerta en cada uno apuntando al
   otro con `targetX`/`targetY` de llegada.
2. Coloca un NPC con `dialog: anciano` y un cofre con `item: pocion`.
3. Define el diálogo del anciano con una opción condicionada
   `not:has:llave` que entrega la llave.
4. Copia `templates/rpg/tables.json` a `assets/rpg/` y valida con
   `RpgTables.load(...).validate()` antes de jugar.
5. Pulsa **Probar desde el mapa…**, elige el pueblo y juega: habla con el
   anciano, abre el cofre y cruza a la ruta; el combate con el slime se
   resuelve con `Battle` y sube de nivel al ganar.

---

*Documentación generada a partir del código en `master`. Versiones y
comportamientos verificados con `./gradlew build` (83 tests en verde).*
