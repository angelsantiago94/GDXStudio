package {{package}};

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.gdxstudio.rpg.GameState;
import com.gdxstudio.rpg.RpgEngine;
import com.gdxstudio.rpg.RpgRenderer;
import com.gdxstudio.rpg.RpgTables;

/**
 * Plantilla RPG de ejemplo: pueblo y ruta conectados, un NPC que habla,
 * un cofre con poción y una puerta. Lee assets/rpg/start.json si existe
 * (acción «Probar desde el mapa…» del plugin).
 */
public class RpgGame extends ApplicationAdapter {
    private final GameState state = new GameState();
    private RpgEngine engine;
    private RpgRenderer renderer;
    private OrthographicCamera camera;

    @Override
    public void create() {
        RpgTables tables = RpgTables.load(Gdx.files.internal("rpg/tables.json").readString());
        java.util.List<String> errors = tables.validate();
        if (!errors.isEmpty()) throw new IllegalStateException(String.join(", ", errors));
        camera = new OrthographicCamera(640, 480);
        String map = "pueblo";
        int x = 1, y = 1;
        FileHandle start = Gdx.files.internal("rpg/start.json");
        if (start.exists()) {
            JsonValue json = new JsonReader().parse(start);
            map = json.getString("map", map);
            x = json.getInt("x", x);
            y = json.getInt("y", y);
        }
        loadMap(map, x, y);
        engine.setTeleportListener((target, tx, ty) -> loadMap(target, tx, ty));
    }

    private void loadMap(String map, int x, int y) {
        engine = new RpgEngine(state);
        engine.loadMap(Gdx.files.internal("maps/" + map + ".tmx"), x, y);
        renderer = new RpgRenderer(engine.map());
    }

    @Override
    public void render() {
        if (Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.UP)) engine.move(0, 1);
        if (Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.DOWN)) engine.move(0, -1);
        if (Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.LEFT)) engine.move(-1, 0);
        if (Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.RIGHT)) engine.move(1, 0);
        if (Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.E)) {
            var result = engine.interact(0, 1);
            Gdx.app.log("RpgGame", result.action.name());
        }
        camera.position.set(engine.playerX() * 32 + 16, engine.playerY() * 32 + 16, 0);
        camera.update();
        renderer.render(camera);
    }

    @Override
    public void dispose() {
        if (renderer != null) renderer.dispose();
    }
}
