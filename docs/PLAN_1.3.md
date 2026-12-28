# GdxStudio 1.3 — Importar pantallas existentes (plan)

Anexo del 27 de diciembre de 2026. Rama: `1.3-import` (en GdxStudio y, para
la primera prueba, en la aplicación importada). Reglas heredadas: una fase
por vez con aprobación; `./gradlew build` antes de cada commit; si el formato
`.ui.json` cambia, subir `version` y migración probada; no borrar ni
reescribir lógica existente sin aprobación.

## Revisión previa (estado actual)

- Formato **v3** (`UiParser.SUPPORTED_VERSION = 3`): nodos con `type`, `id`,
  `props` escalares, `cell` (solo en filas de `Table`), `rows`/`children`,
  `animations`, `orientation` y `extra` (campos desconocidos conservados).
  Migración en parseo: versiones 1 y 2 se aceptan y se reescriben a v3.
- `WidgetRegistry` mapea 17 tipos Scene2D (`Table`, `Stack`, `Container`,
  `ScrollPane`, `SplitPane`, `Window`, `Label`, `TextButton`, `ImageButton`,
  `Image`, `CheckBox`, `TextField`, `TextArea`, `Slider`, `ProgressBar`,
  `SelectBox`, `List`) a `WidgetDef` con `PropDef` por propiedad; `UiLoader`
  aplica props y celdas. La captura es la operación inversa: actor → nodo.
- La vista previa corre en un proceso aparte (`renderer` + socket), así que
  la captura puede reutilizar ese patrón: un proceso de captura ejecuta la
  pantalla original en escritorio y vuelca el árbol de su `Stage`.
- Los tests de `runtime` no usan GL: los widgets se construyen con una
  `Skin` de prueba. La captura debe ser igual de testeable sin GL.
- Candidata a primera prueba: una pantalla simple de **Personatro**
  (`MainMenuScreen` es demasiado compleja: 639 líneas con dibujo propio;
  evaluar `SettingsScreen` o similar en su rama antes de decidir).

## F1 — Captura en ejecución

- Nuevo módulo `importer` (Java 8, `--release 8`, sin GL en la lógica):
  `StageCapture` recorre el árbol de actores de un `Stage` y produce un
  `UiDocument` v3: jerarquía, `props` legibles desde cada widget
  (texto, tamaños, rangos…), celdas de `Table` y el estilo de la `Skin`
  usado por cada widget. Los actores sin equivalente en `WidgetRegistry`
  se conservan como nodos de tipo propio (declarados en `widgets.json`)
  y se anotan en el informe (F2).
- `CaptureHarness`: proceso separado (mismo patrón que `renderer`) que
  instancia la pantalla objetivo con su `Skin` y escribe el `.ui.json`
  capturado; el plugin lo lanza y abre el resultado en el editor.
- Criterio: la pantalla importada se ve igual que la original en la
  resolución de captura (comparación visual en el editor + test de
  round-trip captura → `UiLoader` → mismos actores principales).

## F2 — Informe de importación

- `ImportReport` generado junto al `.ui.json`: widgets propios no
  registrados, dibujo directo con `SpriteBatch`, medidas calculadas en
  código, estilos creados en código y elementos condicionales al estado.
  Nada se omite en silencio: cada elemento no convertido queda listado
  con su causa y su posición en el árbol.

## F3 — Revisión

- Asignación de `id` claros (derivados del tipo y del texto cuando
  exista) y vista de comparación original vs. importación en varias
  resoluciones (reutiliza el proceso `renderer` con `RESIZE`).

## F4 — Migración asistida

- Propuesta de cambios en el Java: cargar el `.ui.json` con `UiLoader`
  y reenlazar los listeners por `id`. Se muestra la diferencia (diff)
  antes de aplicar; sin aprobación no se toca el código. La lógica
  existente no se borra: solo se sustituye la construcción de la UI.
- Criterio: la aplicación compila y la pantalla se comporta como antes.

## Fuera de alcance

Editar visualmente el Java original y sincronizar en ambos sentidos.
Tras migrar, el `.ui.json` es el origen de la interfaz.

## Primera prueba

Una sola pantalla sencilla de una aplicación real (Personatro, en su
propia rama) y revisión del informe de importación antes de continuar
con las demás.
