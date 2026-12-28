package com.gdxstudio.rpg;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import java.util.HashMap;
import java.util.Map;

/** Motor mínimo de mundo RPG: carga mapas, mueve por casillas e interactúa. */
public final class RpgEngine {
    public interface TeleportListener {
        void onTeleport(String map, int tileX, int tileY);
    }

    private final GameState state;
    private TiledMap map;
    private MapGrid grid;
    private int playerX;
    private int playerY;
    private TeleportListener teleportListener;

    public RpgEngine(GameState state) {
        this.state = state;
    }

    public void setTeleportListener(TeleportListener listener) {
        this.teleportListener = listener;
    }

    public void loadMap(FileHandle file, int startX, int startY) {
        map = new TmxMapLoader().load(file.path());
        TiledMapTileLayer layer = (TiledMapTileLayer) map.getLayers().get(0);
        int[][] gids = new int[layer.getHeight()][layer.getWidth()];
        for (int y = 0; y < layer.getHeight(); y++)
            for (int x = 0; x < layer.getWidth(); x++) {
                TiledMapTileLayer.Cell cell = layer.getCell(x, y);
                gids[y][x] = cell == null || cell.getTile() == null ? 0 : cell.getTile().getId();
            }
        grid = new MapGrid(layer.getWidth(), layer.getHeight(), gids);
        for (com.badlogic.gdx.maps.tiled.TiledMapTileSet tileset : map.getTileSets()) {
            for (com.badlogic.gdx.maps.tiled.TiledMapTile tile : tileset) {
                Object blocked = tile.getProperties().get("blocked");
                if (Boolean.TRUE.equals(blocked) || "true".equals(String.valueOf(blocked)))
                    grid.blockGid(tile.getId());
            }
        }
        playerX = startX;
        playerY = startY;
    }

    public void move(int dx, int dy) {
        int[] next = grid.tryMove(playerX, playerY, dx, dy);
        playerX = next[0];
        playerY = next[1];
    }

    /** Interactúa con el objeto de la casilla adyacente en la dirección dada. */
    public Event.Result interact(int dx, int dy) {
        int targetX = playerX + dx;
        int targetY = playerY + dy;
        int tileWidth = map.getProperties().get("tilewidth", 32, Integer.class);
        int tileHeight = map.getProperties().get("tileheight", 32, Integer.class);
        for (int layerIndex = 0; layerIndex < map.getLayers().size(); layerIndex++) {
            com.badlogic.gdx.maps.MapLayer layer = map.getLayers().get(layerIndex);
            if (!"eventos".equals(layer.getName()) && !"objects".equals(layer.getName())) continue;
            for (MapObject object : layer.getObjects()) {
                if (!(object instanceof RectangleMapObject)) continue;
                Rectangle rect = ((RectangleMapObject) object).getRectangle();
                if ((int) (rect.x / tileWidth) == targetX && (int) (rect.y / tileHeight) == targetY) {
                    Map<String, String> properties = new HashMap<>();
                    for (String key : new String[]{"type", "dialog", "item", "requires",
                            "targetMap", "targetX", "targetY", "once"})
                        if (object.getProperties().containsKey(key))
                            properties.put(key, String.valueOf(object.getProperties().get(key)));
                    Event.Kind kind = Event.Kind.valueOf(
                            properties.getOrDefault("type", "NPC").toUpperCase());
                    Event event = Event.fromProperties(kind, targetX, targetY, properties);
                    Event.Result result = event.execute(state);
                    if (result.action == Event.Result.Action.TELEPORT && teleportListener != null)
                        teleportListener.onTeleport(result.targetMap, result.targetX, result.targetY);
                    return result;
                }
            }
        }
        return Event.Result.of(Event.Result.Action.NONE);
    }

    public int playerX() { return playerX; }
    public int playerY() { return playerY; }
    public TiledMap map() { return map; }
    public MapGrid grid() { return grid; }
    public GameState state() { return state; }
}
