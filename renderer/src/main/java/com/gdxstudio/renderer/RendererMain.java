package com.gdxstudio.renderer;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Fase 0: proceso que dibuja un Stage con un botón, envía fotogramas RGB por
 * socket al panel del plugin y recibe entrada/zoom/resize por líneas de texto.
 * Protocolo: MOUSE x y button pressed pw ph | DRAG x y pw ph |
 *            RESIZE w h | ZOOM f | SHUTDOWN
 */
public class RendererMain implements ApplicationListener {
    static final int BASE_W = 1280, BASE_H = 720;
    private static final long FRAME_INTERVAL_MS = 33;

    private final Socket socket;
    private final String fontPath;
    private final Queue<String> commands = new ConcurrentLinkedQueue<>();
    private DataOutputStream out;
    private Stage stage;
    private FitViewport viewport;
    private volatile double zoom = 1.0;
    private volatile boolean shutdown;
    private long lastFrameSent;

    public RendererMain(Socket socket, String fontPath) {
        this.socket = socket;
        this.fontPath = fontPath;
        Thread reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                String line;
                while (!shutdown && (line = in.readLine()) != null) commands.offer(line);
            } catch (IOException ignored) {
                // Conexión cerrada: el bucle de render termina con el proceso.
            }
        }, "renderer-commands");
        reader.setDaemon(true);
        reader.start();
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
        try (ServerSocket server = new ServerSocket(0)) {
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
        Skin skin = buildSkin(fontPath);
        viewport = new FitViewport(BASE_W, BASE_H);
        stage = new Stage(viewport);
        Table table = new Table(skin);
        table.setFillParent(true);
        table.add(new Label("GdxStudio Preview", skin)).padBottom(16).row();
        TextButton button = new TextButton("Click me: 0", skin);
        button.addListener(new ClickListener() {
            int count;
            @Override
            public void clicked(InputEvent event, float x, float y) {
                button.setText("Click me: " + (++count));
            }
        });
        table.add(button).width(280).height(72);
        stage.addActor(table);
        applyZoom();
    }

    @Override
    public void resume() {
        // Fase 0: sin estado que restaurar.
    }

    @Override
    public void pause() {
        // Fase 0: sin estado que guardar.
    }

    @Override
    public void render() {
        processCommands();
        stage.act(Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f));
        stage.draw();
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

    private void applyZoom() {
        viewport.setWorldSize((float) (BASE_W / zoom), (float) (BASE_H / zoom));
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
                        if ("1".equals(p[4])) stage.touchDown(sx, sy, 0, button);
                        else stage.touchUp(sx, sy, 0, button);
                    }
                    case "DRAG" -> stage.touchDragged(toScreenX(Integer.parseInt(p[1]), Integer.parseInt(p[3])),
                            toScreenY(Integer.parseInt(p[2]), Integer.parseInt(p[4])), 0);
                    case "RESIZE" -> {
                        Gdx.graphics.setWindowedMode(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                        applyZoom();
                    }
                    case "ZOOM" -> { zoom = Double.parseDouble(p[1]); applyZoom(); }
                    case "SHUTDOWN" -> { shutdown = true; Gdx.app.exit(); }
                    default -> { /* ignorado */ }
                }
            } catch (Exception ignored) {
                // Comando mal formado: se descarta sin tumbar el renderer.
            }
        }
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
            out.writeInt(w);
            out.writeInt(h);
            out.write(FrameFlip.flip(data, w, h));
            out.flush();
        } catch (IOException e) {
            shutdown = true;
            Gdx.app.exit();
        }
    }

    private Skin buildSkin(String fontPath) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(new FileHandle(fontPath));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 24;
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        Skin skin = new Skin();
        skin.add("default", font);
        TextureRegionDrawable up = solidDrawable(0.85f, 0.85f, 0.92f);
        TextureRegionDrawable down = solidDrawable(0.55f, 0.55f, 0.65f);
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = font;
        style.up = up;
        style.down = down;
        style.fontColor = new com.badlogic.gdx.graphics.Color(0.1f, 0.1f, 0.15f, 1f);
        skin.add("default", style);
        skin.add("default", new Label.LabelStyle(font, new com.badlogic.gdx.graphics.Color(0.1f, 0.1f, 0.15f, 1f)));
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
