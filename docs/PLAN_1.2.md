# GdxStudio 1.2 — Plan de ejecución (mapas y RPG)

Anexo: `GdxStudio versión 1.2, mapas y RPG.md`. Estado previo verificado:
fases 0–5 y 1.1 (bloques A–E) cerradas, 67 tests en verde, `master` en
GitHub. Este plan se propone **antes** de tocar código; cada fase se cierra
con build verde, commit y aprobación expresa.

## Decisiones de diseño (a confirmar)

1. **TMX por DOM, no por modelo propio.** `TmxMapLoader` solo lee. El editor
   carga el `.tmx` en un árbol DOM (`javax.xml`), edita nodos y serializa de
   nuevo. Así se conservan propiedades, capas, objetos y elementos que el
   editor no entienda: un mapa abierto y guardado no pierde información.
   El runtime del juego sigue usando `TmxMapLoader` de libGDX.
2. **Lienzo del editor de mapas en Swing (dentro del plugin).** Los tiles
   se dibujan con `ImageIO` + `Graphics2D`, sin GL ni proceso renderer.
   Repintado por regiones sucias para 200×200 × 4 capas.
3. **Solo ortogonal.** Isométrico y hexagonal fuera de alcance.
4. **Tilesets externos `.tsx` e incrustados.** Se leen ambos; al guardar se
   conserva la forma original. Los tilesets nuevos se crean como `.tsx`
   externos.
5. **`rpg-runtime` como módulo opcional.** Los proyectos normales no lo
   incluyen; el asistente de proyecto genera una variante «RPG» que sí lo
   añade.

## Fase 1 — Editor de mapas

- `TmxDocument`: carga/serialización DOM, acceso a mapa, tilesets, capas de
  tiles, capas de objetos y propiedades. Test de ida y vuelta: un `.tmx`
  de referencia se abre y se guarda sin cambios de estructura.
- Editor `.tmx` (file type nuevo en el plugin): lienzo, paleta de tilesets,
  lista de capas (ordenar, ocultar, bloquear), tamaño de tile configurable.
- Herramientas: pincel, borrador, relleno, rectángulo, selección +
  copiar/pegar. Deshacer/rehacer con la misma pila de comandos del editor
  de UI.
- Colisiones: propiedad `blocked` por tile (preservada si ya existe en el
  mapa). Animaciones de tile: se preservan y se reproducen en el lienzo.
- Autotiles: pintura por terreno con la tabla de 47 tiles de Tiled, limitada
  a tilesets con un tile por terreno; los demás se conservan sin pintar
  autotile. **Riesgo mayor de la fase**; si no entra, se queda en
  «preservar» y se documenta.

**Aceptación:** un mapa creado en GdxStudio se abre en Tiled y en el juego;
uno creado en Tiled se abre y se guarda sin pérdidas; 200×200 con 4 capas
se edita con fluidez.

## Fase 2 — Mundo y eventos

- Objetos del mapa: NPC, puerta, cofre y punto de aparición, con propiedades
  tipadas (`type`, destino, coordenadas, diálogo, objeto…).
- Conexiones entre mapas con comprobación de destinos inexistentes
  (mismo patrón que `UiFlow`).
- `rpg-runtime`: movimiento por casillas, cámara, colisiones, orden de
  dibujo, ejecución de eventos (mostrar texto, dar objeto, cambiar variable,
  teletransportar, iniciar combate).
- Editor de diálogos con opciones y condiciones; textos en `I18NBundle`
  (mismo mecanismo de claves `@clave` que el formato v2/v3).
- Probar el juego desde un punto concreto del mapa.

**Aceptación:** dos mapas conectados, un NPC que entrega un objeto una sola
vez y una puerta que requiere ese objeto, sin escribir código.

## Fase 3 — Datos y combate ✅ (commit 09f36cd)

- Tablas JSON: personajes, objetos, habilidades, enemigos y zonas de
  encuentro, con validación de referencias entre tablas y mapas.
- Combate por turnos de ejemplo (ampliable desde Java), inventario, equipo,
  experiencia y niveles.
- Guardar/cargar partida con versión del formato.
- Juego de ejemplo: pueblo, ruta, encuentros, combate, subida de nivel y
  partida guardada. Gráficos y sonidos propios o libres, con autor y
  licencia anotados.

**Aceptación:** el juego de ejemplo completo, jugable de principio a fin.

## Fuera de alcance (1.2)

Isométrico/hexagonal, editor de niveles 3D, VisUI (diferido en 1.1 E4),
generación procedural de mapas.
