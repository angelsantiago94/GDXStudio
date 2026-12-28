# Migración de SettingsModal a .ui.json

Rama: `import-settings-modal` (GdxStudio) + `1.3-import` (Personatro,
worktree `~/Personatro-import`). Objetivo: que los ajustes sean editables
en GdxStudio sin reescribir la lógica (handlers intactos).

## Hallazgos

- `SettingsModal` (312 líneas) es un `Group` con geometría absoluta
  (panel 1320×880 en 300,100) y helpers `Bal.*`: `Bal.button` (Group de
  imágenes redondeadas + Label), `Bal.textIn` (Label real con fuente
  escalada), `Bal.rr`/`Bal.outlined` (panel y fondo), `Bal.tri`
  (triángulo de la pestaña activa).
- **Personatro no tiene Skin**: ningún `new Skin` en el proyecto. La
  captura F1 produciría un árbol de `Group`/`Image` sin layout
  editable: no sirve directamente.
- Toda la lógica está en handlers puros: `goMainMenu`, `askNewGame`,
  `doConfirm`, `changeVolume`, `setFullscreen`, `onClose`. El estado
  es `tab` (0/1/2) y `confirm` (null/run/meta/newgame).

## Convertible a widgets (estructura)

| Elemento actual | Widget | Notas |
| --- | --- | --- |
| 3 pestañas | `TextButton` ×3 en fila | Activa = color + triángulo (estado) |
| Botones JUEGO (2–4) | `TextButton` | Visibilidad según `inGame` |
| Confirmación Sí/No | `Label` + `TextButton` ×2 | Solo con `confirm != null` |
| Volumen «< % >» | `Label` + `TextButton` ×2 | % dinámico |
| Pantalla completa SÍ/NO | `Label` + `TextButton` ×2 | Resaltado según estado |
| «Atrás» | `TextButton` ancho | `onClose` |

## Se mantiene en código (fondo y decoración)

- Atenuación y panel con borde (`Bal.rr`/`Bal.outlined`): fondo detrás
  de la `Table`, sin equivalente en el formato.
- Triángulo de pestaña activa (`Bal.tri`): decoración de estado,
  añadido por código sobre la pestaña activa.
- Estilos coral/naranja: requieren una `Skin` nueva (ver fase 1).

## Fases

### 1. Skin de Personatro (prerequisito)

Construir una `Skin` (en código, sin pipeline de `skin.json`) con:
`LabelStyle` (fuente de `Bal.textIn`) y `TextButtonStyle` con
drawables 9-patch generados con el mismo redondeo que `Bal.rr`
(coral cara/sombra, naranja, estado apagado). Criterio: un
`TextButton` con la Skin se ve igual que `Bal.button`.

### 2. settings.ui.json + modal Table

Estructura estática en el documento: fila de pestañas, área central
y botón «Atrás». El área central se reconstruye por pestaña (como
hoy: `rebuildContent()`), con sub-documentos o una `Table` generada
por código a partir de filas del documento; los handlers se reenlazan
con `UiScreen.find(id, Tipo.class)` (patrón de `MigrationPlanner`).

### 3. Verificación

Compilar Personatro (`:core` + desktop) y probar bajo Xvfb: las 3
pestañas, confirmaciones Sí/No, stepper de volumen y SÍ/NO de
pantalla completa, con y sin `inGame`.

## Estado

Migración aplicada en Personatro (`1.3-import`, commit `a6a6d74`):
`SettingsModal` usa `Table` + `TextButton`/`Label` reales con
`PersonatroSkin` (estilos en código, NinePatch redondeados). Los
handlers y la máquina de estados son idénticos; fondo y triángulo
siguen en `Bal.*`. Verificado: `:core` y `:lwjgl3` compilan y el
escritorio arranca bajo Xvfb; la revisión visual de las pestañas
queda pendiente en Fedora. La adopción de `.ui.json` (fases 2–3
originales) queda pendiente de una vía de consumo del runtime
(`includeBuild` a ruta absoluta no es portable).

Decisiones tomadas (por generalidad): Skin en código, reconstrucción
por pestaña, triángulo con `Bal.tri`.
