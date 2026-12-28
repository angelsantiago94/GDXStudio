package com.gdxstudio.plugin;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Lienzo del editor: lanza el proceso {@code renderer}, muestra sus
 * fotogramas y reenvía entrada/zoom/resize. Recibe eventos SELECT/ERROR
 * del renderer mediante {@code onEvent}.
 */
public class RendererClient extends JPanel {
    /** Versión del protocolo plugin↔renderer; debe coincidir con RendererMain. */
    public static final int PROTOCOL_VERSION = 1;
    private final JLabel status = new JLabel("Renderer: parado");
    private final JPanel canvas = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image == null) {
                g.drawString("Arrancando renderer…", 16, 24);
                return;
            }
            double scale = Math.min((double) getWidth() / image.getWidth(),
                    (double) getHeight() / image.getHeight());
            int w = Math.max(1, (int) (image.getWidth() * scale));
            int h = Math.max(1, (int) (image.getHeight() * scale));
            g.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        }
    };
    private final Consumer<String> onEvent;
    private volatile BufferedImage image;
    private PrintWriter out;
    private OutputStream rawOut;
    private Process process;
    private double zoom = 1.0;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public RendererClient(Consumer<String> onEvent) {
        this.onEvent = onEvent;
        setLayout(new BorderLayout());
        JToolBar bar = new JToolBar();
        bar.add(status);
        bar.addSeparator();
        bar.add(new JButton(new AbstractAction("Zoom +") {
            @Override public void actionPerformed(ActionEvent e) { setZoom(zoom * 1.25); }
        }));
        bar.add(new JButton(new AbstractAction("Zoom −") {
            @Override public void actionPerformed(ActionEvent e) { setZoom(zoom / 1.25); }
        }));
        bar.add(new JButton(new AbstractAction("Zoom 100%") {
            @Override public void actionPerformed(ActionEvent e) { setZoom(1.0); }
        }));
        add(bar, BorderLayout.NORTH);
        canvas.setBackground(Color.BLACK);
        canvas.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { sendMouse(e, true); }
            @Override public void mouseReleased(MouseEvent e) { sendMouse(e, false); }
        });
        canvas.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                send("DRAG " + e.getX() + " " + e.getY() + " " + canvas.getWidth() + " " + canvas.getHeight());
            }
        });
        canvas.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                send("RESIZE " + canvas.getWidth() + " " + canvas.getHeight());
            }
        });
        add(canvas, BorderLayout.CENTER);
        executor.execute(this::startRenderer);
    }

    public void sendLoad(String json, String fileName) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        synchronized (this) {
            if (rawOut == null) return;
            try {
                String header = "LOAD " + bytes.length + (fileName == null ? "" : " " + fileName) + "\n";
                rawOut.write(header.getBytes(StandardCharsets.UTF_8));
                rawOut.write(bytes);
                rawOut.flush();
            } catch (IOException ignored) {
                // Socket cerrado: el renderer se reiniciará al cerrar el editor.
            }
        }
    }

    public void sendSelect(String id) {
        send(id == null ? "SELECT" : "SELECT " + id);
    }

    public void sendLocale(String locale) {
        send("LOCALE " + locale);
    }

    public void sendOrientation(String mode) {
        send("ORIENTATION " + mode);
    }

    public void setSafeArea(boolean enabled) {
        send("SAFEAREA " + enabled);
    }

    public void setTestData(boolean enabled) {
        send("TESTDATA " + enabled);
    }

    public void capture(String path) {
        send("CAPTURE " + path);
    }

    public void setProfiling(boolean enabled) {
        send("PROFILE " + enabled);
    }

    public void playAnimations() {
        send("PLAY");
    }

    public void sendMouseAt(int x, int y, boolean pressed) {
        send("MOUSE " + x + " " + y + " 1 " + (pressed ? 1 : 0) + " " + canvas.getWidth() + " " + canvas.getHeight());
    }

    public void sendResize(int w, int h) {
        send("RESIZE " + w + " " + h);
    }

    public void setTestMode(boolean enabled) {
        send("TESTMODE " + enabled);
    }

    public void setDebugLines(boolean enabled) {
        send("DEBUGLINES " + enabled);
    }

    /** Suelta de la paleta sobre el lienzo: el panel añade el nodo al actor seleccionado. */
    public void setPaletteDropHandler(java.util.function.BiConsumer<String, Point> handler) {
        canvas.setDropTarget(new DropTarget(canvas, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
            @Override
            public void drop(DropTargetDropEvent e) {
                try {
                    if (!e.getTransferable().isDataFlavorSupported(UiDrag.PALETTE)) {
                        e.rejectDrop();
                        return;
                    }
                    String type = (String) e.getTransferable().getTransferData(UiDrag.PALETTE);
                    handler.accept(type, e.getLocation());
                    e.dropComplete(true);
                } catch (Exception ex) {
                    e.rejectDrop();
                }
            }
        }));
    }

    private void setZoom(double value) {
        zoom = Math.max(0.25, Math.min(4.0, value));
        send("ZOOM " + zoom);
    }

    private void sendMouse(MouseEvent e, boolean pressed) {
        send("MOUSE " + e.getX() + " " + e.getY() + " " + e.getButton() + " "
                + (pressed ? 1 : 0) + " " + canvas.getWidth() + " " + canvas.getHeight());
    }

    private synchronized void send(String command) {
        if (out != null) {
            out.println(command);
            out.flush();
        }
    }

    /** Busca renderer-*-all.jar junto al jar del plugin (CodeSource puede ser null). */
    private static Path locateRendererJar() {
        java.util.List<Path> candidates = new java.util.ArrayList<>();
        try {
            java.net.URL location = RendererClient.class.getProtectionDomain().getCodeSource().getLocation();
            if (location != null) candidates.add(Path.of(location.toURI()).getParent());
        } catch (Exception ignored) {
        }
        try {
            java.net.URL resource = RendererClient.class.getResource(
                    "/" + RendererClient.class.getName().replace('.', '/') + ".class");
            if (resource != null && "jar".equals(resource.getProtocol())) {
                String file = resource.getFile();
                candidates.add(Path.of(java.net.URI.create(file.substring(0, file.indexOf('!')))).getParent());
            } else if (resource != null) {
                candidates.add(Path.of(resource.toURI()).getParent().getParent());
            }
        } catch (Exception ignored) {
        }
        for (Path dir : candidates) {
            if (dir == null || !Files.isDirectory(dir)) continue;
            try (var stream = Files.list(dir)) {
                return stream.filter(p -> p.getFileName().toString().matches("renderer-.*-all\\.jar"))
                        .findFirst().orElse(null);
            } catch (IOException ignored) {
            }
        }
        return null;
    }

    private void startRenderer() {
        try {
            Path rendererJar = locateRendererJar();
            if (rendererJar == null) {
                status.setText("Renderer: no se encuentra renderer-*-all.jar junto al plugin");
                return;
            }
            String font = findFont();
            if (font == null) {
                status.setText("Renderer: no se encuentra una fuente .ttf del sistema");
                return;
            }
            Path portFile = Files.createTempFile("gdxstudio-port", ".txt");
            Path logFile = Path.of(System.getProperty("java.io.tmpdir"), "gdxstudio-renderer.log");
            String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            process = new ProcessBuilder(java, "-cp", rendererJar.toString(),
                    "com.gdxstudio.renderer.RendererMain",
                    "--port-file", portFile.toString(), "--font", font)
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.to(logFile.toFile()))
                    .start();
            int port = -1;
            for (int i = 0; i < 60 && port < 0; i++) {
                Thread.sleep(250);
                String content = Files.exists(portFile) ? Files.readString(portFile).trim() : "";
                if (!content.isEmpty()) port = Integer.parseInt(content);
            }
            if (port < 0) {
                status.setText("Renderer: no respondió (ver " + logFile + ")");
                return;
            }
            Socket socket = new Socket("127.0.0.1", port);
            rawOut = socket.getOutputStream();
            out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(rawOut)));
            status.setText("Renderer: en marcha (puerto " + port + ")");
            Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown, "renderer-shutdown"));
            new Thread(() -> readMessages(socket), "renderer-messages").start();
            send("HELLO " + PROTOCOL_VERSION);
            send("RESIZE " + Math.max(canvas.getWidth(), 640) + " " + Math.max(canvas.getHeight(), 360));
        } catch (Exception e) {
            status.setText("Renderer: error — " + e.getMessage());
        }
    }

    private void readMessages(Socket socket) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()))) {
            while (!socket.isClosed()) {
                int type = in.read();
                if (type < 0) break;
                if (type == 1) {
                    int w = in.readInt(), h = in.readInt();
                    byte[] rgb = new byte[w * h * 3];
                    in.readFully(rgb);
                    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            int i = (y * w + x) * 3;
                            img.setRGB(x, y, 0xFF000000 | ((rgb[i] & 0xFF) << 16) | ((rgb[i + 1] & 0xFF) << 8) | (rgb[i + 2] & 0xFF));
                        }
                    }
                    BufferedImage ready = img;
                    SwingUtilities.invokeLater(() -> { image = ready; canvas.repaint(); });
                } else if (type == 2) {
                    int len = in.readInt();
                    byte[] bytes = new byte[len];
                    in.readFully(bytes);
                    String event = new String(bytes, StandardCharsets.UTF_8);
                    if (event.startsWith("HELLO ")) {
                        int version = Integer.parseInt(event.substring(6).trim());
                        if (version != PROTOCOL_VERSION)
                            SwingUtilities.invokeLater(() -> status.setText(
                                    "Renderer: versión de protocolo incompatible (" + version + " != " + PROTOCOL_VERSION + ")"));
                        continue;
                    }
                    if (event.startsWith("PROTOCOL_MISMATCH")) {
                        SwingUtilities.invokeLater(() -> status.setText("Renderer: " + event));
                        shutdown();
                        continue;
                    }
                    if (event.startsWith("STATS ")) {
                        SwingUtilities.invokeLater(() -> status.setText("Renderer: " + event.substring(6)));
                        continue;
                    }
                    SwingUtilities.invokeLater(() -> onEvent.accept(event));
                }
            }
        } catch (IOException ignored) {
            // Socket cerrado: el lienzo deja de recibir fotogramas.
        }
    }

    private String findFont() {
        for (String dir : new String[]{"/usr/share/fonts", "/usr/local/share/fonts",
                System.getProperty("user.home") + "/.local/share/fonts"}) {
            Path base = Path.of(dir);
            if (!Files.isDirectory(base)) continue;
            try (var stream = Files.walk(base, 4)) {
                String found = stream.filter(p -> p.getFileName().toString().equals("DejaVuSans.ttf"))
                        .findFirst().map(Path::toString).orElse(null);
                if (found != null) return found;
            } catch (IOException ignored) {
            }
        }
        // Respaldo: la fuente empaquetada con el plugin (project-template).
        try (var in = getClass().getResourceAsStream("/project-template/assets/fonts/DejaVuSans.ttf")) {
            if (in == null) return null;
            Path target = Files.createTempFile("gdxstudio-DejaVuSans", ".ttf");
            Files.copy(in, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return target.toString();
        } catch (IOException ignored) {
            return null;
        }
    }

    public void shutdown() {
        try {
            send("SHUTDOWN");
        } catch (Exception ignored) {
            // El socket puede ya estar cerrado.
        }
        if (process != null && process.isAlive()) {
            process.destroy();
            try {
                if (!process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS))
                    process.destroyForcibly();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            }
        }
        executor.shutdownNow();
    }
}
