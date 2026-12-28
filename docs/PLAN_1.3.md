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

## F1 — Captura en ejecución ✅ (commits d066bbf, d89555a)

- `StageCapture` en `runtime`: árbol de actores → `UiDocument` v3 (props y
  celdas de `Table`, ids únicos, avisos para tipos no registrados). 3 tests.
- Módulo `capture`: `CaptureMain` (proceso LWJGL3 aparte) + `CapturableScreen`
  + `FixtureScreen`; tarea `:capture:runCapture` verificada bajo Xvfb:
  escribe `fixture.ui.json` válido (5 filas, 0 avisos).
- Hallazgo: la UI de Personatro es dibujo propio con helpers `Bal.*`
  (`SettingsModal` = `Group` de Images/Labels con posición absoluta), no
  widgets Scene2D. La primera prueba real usa la fixture; `SettingsModal`
  queda como caso de estrés para F2. La rama `1.3-import` de Personatro se
  creó como worktree desde `main` (sin tocar el checkout sucio).

## F2 — Informe de importación ✅

`ImportReport` en `runtime`: CUSTOM_WIDGET, ABSOLUTE_LAYOUT, HIDDEN_STATE,
UNNAMED_DRAWABLE, STYLE_IN_CODE y MULTIPLE_ROOTS. El harness escribe el
informe junto al `.ui.json`. 3 tests.

## F3 — Revisión ✅

`IdAssigner` (ids claros tipo+texto: `btn_jugar`, `chk_musica`) integrado
en `StageCapture`; `ImportComparison` (diff estructural sin viewport).
El harness captura en 3 resoluciones y las compara: idénticas.
3 tests.

## F4 — Migración asistida ✅

`MigrationPlanner` en `capture`: genera la clase que carga el `.ui.json`
con `UiLoader` y reenlaza listeners con `UiScreen.find(id, Tipo.class)`,
produce un diff unificado (LCS) para revisar antes de aplicar y lista
los nodos interactivos sin binding. No aplica nada por sí solo.
3 tests.

## Estado

Las cuatro fases están implementadas y verificadas en `1.3-import`
(95 tests en verde). Pendiente de la primera migración real en
Personatro: `SettingsModal` usa dibujo propio (`Bal.*`), por lo que
su importación producirá un informe con ABSOLUTE_LAYOUT/UNNAMED_DRAWABLE
y requerirá decidir qué se convierte a widgets y qué se mantiene.

## Fuera de alcance

Editar visualmente el Java original y sincronizar en ambos sentidos.
Tras migrar, el `.ui.json` es el origen de la interfaz.

## Primera prueba

Una sola pantalla sencilla de una aplicación real (Personatro, en su
propia rama) y revisión del informe de importación antes de continuar
con las demás.
