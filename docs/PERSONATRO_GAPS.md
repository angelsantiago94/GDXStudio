# Personatro → GdxStudio: huecos detectados

Revisión de `~/Personatro` (rama `feat/comfy-assets`, 132 clases Java,
34 en `ui/`) tras la auditoría Scene2D de 2026-12-27. Qué ya cubre
GdxStudio y qué falta si Personatro migra más pantallas.

## Ya cubierto

- **Animaciones**: `UiAnimation` soporta fadeIn/fadeOut/moveBy/moveTo/
  scaleTo/rotateTo — cubre las de `ScoringPlayback` salvo `delay` y
  `removeActor` (secuencias en código con `Actions.sequence`).
- **Skin en código**: el patrón de `PersonatroSkin` (NinePatch
  redondeados teñidos) coincide con el `sample` de GdxStudio y con el
  primitivo `RoundedNinePatch` del runtime.
- **Guardado versionado**: `meta.json`/`run.json` con `version` =
  mismo patrón que `SaveData` de la 1.2 Fase 3.
- **Sin audio ni i18n**: Personatro no usa `Sound`/`Music` ni locales
  (español fijo); GdxStudio no necesita soporte de audio y su i18n
  ya va por delante.
- **FitViewport 1920×1080 + ciclo de vida de Stage**: `UiScreen`
  deja la creación del Stage a la app; sin cambios necesarios.
- **Importación de UI absoluta**: la 1.3 (F1–F4) ya clasifica el
  dibujo propio y los `Group` con posición absoluta.

## Huecos (por prioridad)

### 1. Arrastrar y mantener pulsado (drag/hold) — medio

`DragReorder` (reordenar cartas), `HoldClock` (pulsación larga) y el
hit-testing manual por AABB de `SellZone`/`BuyZone` no tienen
equivalente declarativo en `.ui.json`. Propuesta mínima: una prop
`draggable` en el nodo y el resto (zonas de drop, gesto) en código
con `find(id)`. No hace falta un sistema de drag completo en el
formato; la declaración basta para que el editor lo muestre.

### 2. Etiquetas MSDF — bajo

`MsdfLabel`/`MsdfFont` (texto con shader MSDF) solo se usan como
respaldo en `BalFonts`. El runtime de GdxStudio es BitmapFont-only.
Opción: tipo de widget propio `MsdfLabel` vía `widgets.json`
(declara el asset y el shader), sin tocar el núcleo.

### 3. ScrollPane sin layout explícito — corregido

`UiLoader` construía el `ScrollPane` sin `layout()` (primer frame
dependiente del auto-layout de `act()`). Arreglado en
`WidgetRegistry` llamando `pane.layout()` tras construirlo.

## Fuera de alcance

- Shader effects por actor (`EditionFx.Shimmer`): decoración de
  juego, no interfaz editable.
- `show()` sin guarda anti-doble-invocación: contrato de
  `Main.setScreen`, no es tema de GdxStudio.
