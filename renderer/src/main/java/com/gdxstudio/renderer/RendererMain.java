package com.gdxstudio.renderer;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiException;
import com.gdxstudio.runtime.UiLoader;
import com.gdxstudio.runtime.UiParser;
import com.gdxstudio.runtime.UiScreen;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Proceso que dibuja la vista previa fuera de pantalla y la envía por socket.
 * Protocolo plugin→renderer (líneas de texto): MOUSE, DRAG, RESIZE, ZOOM,
 * SELECT, SHUTDOWN; LOAD &lt;n&gt; seguido de n bytes de JSON .ui.json.
 * Protocolo renderer→plugin: byte 1 = fotograma (int w, int h, RGB),
 * byte 2 = evento (int len, UTF-8: SELECT &lt;id&gt; | ERROR &lt;msg&gt;).
 */
public class RendererMain implements ApplicationListener {
    /** Versión del protocolo plugin↔renderer; debe coincidir con RendererClient. */
    public static final int PROTOCOL_VERSION = 1;

    static final int BASE_W = 1280, BASE_H = 720;
    private static final long FRAME_INTERVAL_MS = 33;

    private final Socket socket;
    private final String fontPath;
    private final Queue<String> commands = new ConcurrentLinkedQueue<>();
    private volatile String pendingLoad;
    private DataOutputStream out;
    private Stage stage;
    private Viewport viewport;
    private Skin skin;
    private UiScreen screen;
    private ShapeRenderer shapes;
    private volatile double zoom = 1.0;
    private volatile boolean shutdown;
    private volatile String selectedId;
    private volatile boolean testMode;
    private int worldW = BASE_W, worldH = BASE_H;
    private long lastFrameSent;

    public RendererMain(Socket socket, String fontPath) {
        this.socket = socket;
        this.fontPath = fontPath;
        Thread reader = new Thread(() -> {
            try (DataInputStream in = new DataInputStream(socket.getInputStream())) {
                String line;
                while (!shutdown && (line = readLine(in)) != null) {
                    if (line.startsWith("LOAD ")) {
                        String rest = line.substring(5).trim();
                        int space = rest.indexOf(' ');
                        int n = Integer.parseInt(space < 0 ? rest : rest.substring(0, space));
                        if (space >= 0) currentFile = rest.substring(space + 1).trim();
                        byte[] bytes = new byte[n];
                        in.readFully(bytes);
                        pendingLoad = new String(bytes, StandardCharsets.UTF_8);
                    } else {
                        commands.offer(line);
                    }
                }
            } catch (IOException ignored) {
                // Conexión cerrada: el bucle de render termina con el proceso.
            }
        }, "renderer-commands");
        reader.setDaemon(true);
        reader.start();
    }

    private static String readLine(DataInputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') return baos.toString(StandardCharsets.UTF_8);
            if (c != '\r') baos.write(c);
        }
        return baos.size() == 0 ? null : baos.toString(StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws IOException {
        String portFile = null, font = null;
        int w = BASE_W, h = BASE_H;
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--port-file" -> portFile = args[i + 1];
                case "--font" -> font = args[i + 1];
                case "--width" -> w = Integer.parseInt(args[i + 1]);
                case "--height" -> h = Integer.parseInt(args[i + 1]);
                default -> { /* ignorado */ }
            }
        }
        if (portFile == null || font == null) {
            System.err.println("Uso: RendererMain --port-file <f> --font <ttf> [--width W --height H]");
            System.exit(2);
        }
        try (ServerSocket server = new ServerSocket(0, 50, java.net.InetAddress.getLoopbackAddress())) {
            Files.writeString(Path.of(portFile), String.valueOf(server.getLocalPort()));
            Socket client = server.accept();
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setTitle("GdxStudio Renderer");
            config.setWindowedMode(w, h);
            config.setInitialVisible(false);
            new Lwjgl3Application(new RendererMain(client, font), config);
        }
    }

    @Override
    public void create() {
        try {
            out = new DataOutputStream(socket.getOutputStream());
        } catch (IOException e) {
            throw new IllegalStateException("Sin salida de socket", e);
        }
        skin = buildSkin(fontPath);
        viewport = newViewport("fit", worldW, worldH);
        stage = new Stage(viewport);
        shapes = new ShapeRenderer();
        applyZoom();
    }

    @Override
    public void resume() {
    }

    @Override
    public void pause() {
    }

    @Override
    public void render() {
        processCommands();
        if (pendingLoad != null) {
            String json = pendingLoad;
            pendingLoad = null;
            applyLoad(json);
        }
        stage.act(Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f));
        stage.draw();
        drawSelection();
        if (showSafeArea) drawSafeArea();
        if (pendingCapture != null) {
            captureFrame(pendingCapture);
            pendingCapture = null;
        }
        if (profiling && System.currentTimeMillis() - lastStatsSent >= 500) {
            lastStatsSent = System.currentTimeMillis();
            if (profiler != null) {
                sendEvent("STATS drawCalls=" + profiler.getDrawCalls()
                        + " textureBindings=" + profiler.getTextureBindings()
                        + " shaderSwitches=" + profiler.getShaderSwitches());
                profiler.reset();
            }
        }
        long now = System.currentTimeMillis();
        if (now - lastFrameSent >= FRAME_INTERVAL_MS) {
            lastFrameSent = now;
            sendFrame();
        }
    }

    @Override
    public void resize(int width, int height) {
        applyZoom();
    }

    @Override
    public void dispose() {
        shutdown = true;
        try { socket.close(); } catch (IOException ignored) {}
    }

    private String currentFile;
    private Label warningBanner;
    private String locale;
    private String orientationMode = "auto"; // auto | portrait | landscape
    private String lastJson;
    private boolean showSafeArea;
    private boolean testData;
    private boolean profiling;
    private com.badlogic.gdx.graphics.profiling.GLProfiler profiler;
    private long lastStatsSent;
    private String pendingCapture;

    /** Superpone muesca e indicador inferior de un dispositivo de ejemplo (C1). */
    private void drawSafeArea() {
        shapes.setProjectionMatrix(
                new com.badlogic.gdx.math.Matrix4().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(1f, 0f, 0f, 0.55f);
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        shapes.rect(w * 0.3f, h - 28, w * 0.4f, 28); // muesca superior
        shapes.rect(w * 0.35f, 8, w * 0.3f, 6); // indicador inferior
        shapes.end();
    }

    private void captureFrame(String path) {
        try {
            com.badlogic.gdx.graphics.Pixmap pixmap = com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(
                    0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            com.badlogic.gdx.graphics.PixmapIO.writePNG(new com.badlogic.gdx.files.FileHandle(path), pixmap);
            pixmap.dispose();
            sendEvent("CAPTURED " + path);
        } catch (Exception e) {
            sendEvent("ERROR Captura fallida: " + e.getMessage());
        }
    }

    private void applyLoad(String json) {
        lastJson = json;
        try {
            UiDocument doc = UiParser.parse(json);
            String orientation = "auto".equals(orientationMode)
                    ? com.gdxstudio.runtime.OrientationResolver.of(Gdx.graphics.getWidth(), Gdx.graphics.getHeight())
                    : orientationMode;
            UiScreen built = UiLoader.build(doc, skin, locale, orientation, testData);
            worldW = doc.viewportWidth;
            worldH = doc.viewportHeight;
            viewport = newViewport(doc.viewportType, worldW, worldH);
            stage.setViewport(viewport);
            stage.clear();
            stage.addActor(built.root());
            if (built.root() instanceof com.badlogic.gdx.scenes.scene2d.ui.Table)
                ((com.badlogic.gdx.scenes.scene2d.ui.Table) built.root()).setFillParent(true);
            screen = built;
            warningBanner = null;
            applyZoom();
        } catch (UiException e) {
            // Se conserva la última versión válida (§7) y se marca el error.
            String message = (currentFile == null ? "" : currentFile + ": ") + e.getMessage();
            showWarningBanner(message);
            sendEvent("ERROR " + message);
        }
    }

    private void showWarningBanner(String message) {
        if (warningBanner != null) warningBanner.remove();
        Label label = new Label("⚠ " + message, skin, "default");
        label.setColor(com.badlogic.gdx.graphics.Color.RED);
        label.setPosition(8, worldH - 24);
        label.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        stage.addActor(label);
        warningBanner = label;
    }

    private Viewport newViewport(String type, int w, int h) {
        return switch (type == null ? "fit" : type.toLowerCase()) {
            case "extend" -> new ExtendViewport(w, h);
            case "screen" -> new ScreenViewport();
            case "stretch" -> new StretchViewport(w, h);
            default -> new FitViewport(w, h);
        };
    }

    private void drawSelection() {
        if (selectedId == null || screen == null) return;
        Actor actor = screen.findActor(selectedId);
        if (actor == null) return;
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        Vector2 pos = actor.localToStageCoordinates(new Vector2(0, 0));
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(Color.YELLOW);
        shapes.rect(pos.x, pos.y, actor.getWidth(), actor.getHeight());
        shapes.end();
    }

    private void applyZoom() {
        viewport.setWorldSize((float) (worldW / zoom), (float) (worldH / zoom));
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    private void processCommands() {
        String cmd;
        while ((cmd = commands.poll()) != null) {
            String[] p = cmd.split(" ");
            try {
                switch (p[0]) {
                    case "MOUSE" -> {
                        int sx = toScreenX(Integer.parseInt(p[1]), Integer.parseInt(p[5]));
                        int sy = toScreenY(Integer.parseInt(p[2]), Integer.parseInt(p[6]));
                        int button = switch (Integer.parseInt(p[3])) {
                            case 1 -> Input.Buttons.LEFT;
                            case 2 -> Input.Buttons.MIDDLE;
                            default -> Input.Buttons.RIGHT;
                        };
                        if ("1".equals(p[4])) {
                            stage.touchDown(sx, sy, 0, button);
                            if (!testMode && screen != null) {
                                Actor hit = hitActor(screen.root(), sx, sy);
                                if (hit != null) {
                                    String id = screen.idOf(hit);
                                    if (id != null) sendEvent("SELECT " + id);
                                }
                            }
                        } else {
                            stage.touchUp(sx, sy, 0, button);
                        }
                    }
                    case "DRAG" -> stage.touchDragged(toScreenX(Integer.parseInt(p[1]), Integer.parseInt(p[3])),
                            toScreenY(Integer.parseInt(p[2]), Integer.parseInt(p[4])), 0);
                    case "RESIZE" -> {
                        Gdx.graphics.setWindowedMode(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                        applyZoom();
                        if ("auto".equals(orientationMode) && lastJson != null) applyLoad(lastJson);
                    }
                    case "LOCALE" -> { locale = p.length > 1 ? p[1] : null; if (lastJson != null) applyLoad(lastJson); }
                    case "ORIENTATION" -> {
                        orientationMode = p.length > 1 ? p[1] : "auto";
                        if (lastJson != null) applyLoad(lastJson);
                    }
                    case "SAFEAREA" -> showSafeArea = p.length > 1 && Boolean.parseBoolean(p[1]);
                    case "TESTDATA" -> { testData = p.length > 1 && Boolean.parseBoolean(p[1]); if (lastJson != null) applyLoad(lastJson); }
                    case "CAPTURE" -> pendingCapture = p.length > 1 ? p[1] : null;
                    case "PLAY" -> { if (lastJson != null) applyLoad(lastJson); } // Reconstruye: reinicia las Actions.
                    case "PROFILE" -> {
                        profiling = p.length > 1 && Boolean.parseBoolean(p[1]);
                        profiler = profiling ? new com.badlogic.gdx.graphics.profiling.GLProfiler(Gdx.graphics) : null;
                    }
                    case "ZOOM" -> { zoom = Double.parseDouble(p[1]); applyZoom(); }
                    case "SELECT" -> selectedId = p.length > 1 ? p[1] : null;
                    case "TESTMODE" -> testMode = p.length > 1 && Boolean.parseBoolean(p[1]);
                    case "DEBUGLINES" -> stage.setDebugAll(p.length > 1 && Boolean.parseBoolean(p[1]));
                    case "SHUTDOWN" -> { shutdown = true; Gdx.app.exit(); }
                    case "HELLO" -> {
                        int version = p.length > 1 ? Integer.parseInt(p[1]) : -1;
                        if (version != PROTOCOL_VERSION) {
                            sendEvent("PROTOCOL_MISMATCH " + version + " != " + PROTOCOL_VERSION);
                            shutdown = true;
                            Gdx.app.exit();
                        } else {
                            sendEvent("HELLO " + PROTOCOL_VERSION);
                        }
                    }
                    default -> { /* ignorado */ }
                }
            } catch (Exception ignored) {
                // Comando mal formado: se descarta sin tumbar el renderer.
            }
        }
    }

    /**
     * Hit-test recursivo: {@code Stage.hit} no distingue los widgets de sus
     * actores internos (p. ej. la Label de un TextButton). Se para en el
     * primer actor con id de pantalla.
     */
    private Actor hitActor(Actor actor, float sx, float sy) {
        Vector2 local = actor.screenToLocalCoordinates(new Vector2(sx, sy));
        if (local.x < 0 || local.x >= actor.getWidth() || local.y < 0 || local.y >= actor.getHeight()) return null;
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.Group group) {
            for (int i = group.getChildren().size - 1; i >= 0; i--) {
                Actor hit = hitActor(group.getChildren().get(i), sx, sy);
                if (hit != null) return hit;
            }
        }
        return screen != null && screen.idOf(actor) != null ? actor : null;
    }

    private int toScreenX(int panelX, int panelW) {
        return panelW <= 0 ? panelX : (int) (panelX * (double) Gdx.graphics.getWidth() / panelW);
    }

    private int toScreenY(int panelY, int panelH) {
        return panelH <= 0 ? panelY : (int) (panelY * (double) Gdx.graphics.getHeight() / panelH);
    }

    private void sendFrame() {
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        GL20 gl = Gdx.gl;
        gl.glPixelStorei(GL20.GL_PACK_ALIGNMENT, 1);
        ByteBuffer buf = ByteBuffer.allocateDirect(w * h * 3);
        gl.glReadPixels(0, 0, w, h, GL20.GL_RGB, GL20.GL_UNSIGNED_BYTE, buf);
        // glReadPixels no mueve la posición: hay que fijar posición/límite a mano.
        buf.position(0);
        buf.limit(w * h * 3);
        byte[] data = new byte[w * h * 3];
        buf.get(data);
        try {
            out.writeByte(1);
            out.writeInt(w);
            out.writeInt(h);
            out.write(FrameFlip.flip(data, w, h));
            out.flush();
        } catch (IOException e) {
            shutdown = true;
            Gdx.app.exit();
        }
    }

    private void sendEvent(String event) {
        try {
            byte[] bytes = event.getBytes(StandardCharsets.UTF_8);
            out.writeByte(2);
            out.writeInt(bytes.length);
            out.write(bytes);
            out.flush();
        } catch (IOException ignored) {
            // Socket cerrado: el bucle de render se apagará en el siguiente fotograma.
        }
    }

    private Skin buildSkin(String fontPath) {
        com.gdxstudio.runtime.SkinOverride override = com.gdxstudio.runtime.SkinOverride.loadFromAssets();
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(new FileHandle(fontPath));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = override.fontSize;
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        Skin skin = new Skin();
        skin.add("default", font);
        float[] up = com.gdxstudio.runtime.SkinOverride.fromHex(override.buttonUp);
        float[] down = com.gdxstudio.runtime.SkinOverride.fromHex(override.buttonDown);
        float[] text = com.gdxstudio.runtime.SkinOverride.fromHex(override.fontColor);
        TextureRegionDrawable upDrawable = solidDrawable(up[0], up[1], up[2]);
        TextureRegionDrawable downDrawable = solidDrawable(down[0], down[1], down[2]);
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = font;
        style.up = upDrawable;
        style.down = downDrawable;
        style.fontColor = new Color(text[0], text[1], text[2], 1f);
        skin.add("default", style);
        skin.add("default", new Label.LabelStyle(font, new Color(text[0], text[1], text[2], 1f)));
        return skin;
    }

    private TextureRegionDrawable solidDrawable(float r, float g, float b) {
        Pixmap pix = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
        pix.setColor(r, g, b, 1f);
        pix.fill();
        TextureRegionDrawable drawable = new TextureRegionDrawable(new TextureRegion(new Texture(pix)));
        pix.dispose();
        return drawable;
    }
}
