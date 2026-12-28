package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiParser;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Capturas en lote (C4): renderiza cada pantalla en varias resoluciones e
 * idiomas y guarda un PNG por combinación en la carpeta indicada.
 */
public final class BatchCaptures {
    public record Resolution(int width, int height) {}

    public static final List<Resolution> RESOLUTIONS =
            List.of(new Resolution(1280, 720), new Resolution(720, 1280), new Resolution(1920, 1080));

    /** Nombres de archivo de captura: {@code <pantalla>_<w>x<h>[_<locale>].png}. */
    public static String fileName(String screen, Resolution resolution, String locale) {
        return screen + "_" + resolution.width() + "x" + resolution.height()
                + (locale == null ? "" : "_" + locale) + ".png";
    }

    public static void run(Path uiDir, Path outDir, java.util.function.Consumer<String> progress) throws Exception {
        Files.createDirectories(outDir);
        List<Path> screens = new ArrayList<>();
        try (Stream<Path> stream = Files.list(uiDir)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".ui.json")).sorted().forEach(screens::add);
        }
        java.util.concurrent.atomic.AtomicReference<CountDownLatch> capturedRef = new java.util.concurrent.atomic.AtomicReference<>();
        JFrame frame = new JFrame("GdxStudio — capturas");
        frame.setVisible(false);
        RendererClient client = new RendererClient(event -> {
            if (event.startsWith("CAPTURED")) {
                CountDownLatch latch = capturedRef.get();
                if (latch != null) latch.countDown();
            }
        });
        frame.add(client);
        frame.pack();
        try {
            for (Path screen : screens) {
                String json = Files.readString(screen);
                List<String> locales = UiParser.parse(json).i18n == null
                        ? List.of(null) : List.copyOf(UiParser.parse(json).i18n.locales.keySet());
                String screenName = screen.getFileName().toString().replace(".ui.json", "");
                for (Resolution resolution : RESOLUTIONS) {
                    for (String locale : locales) {
                        client.sendLoad(json, screen.getFileName().toString());
                        client.sendResize(resolution.width(), resolution.height());
                        if (locale != null) client.sendLocale(locale);
                        Path out = outDir.resolve(fileName(screenName, resolution, locale));
                        CountDownLatch captured = new CountDownLatch(1);
                        capturedRef.set(captured);
                        client.capture(out.toAbsolutePath().toString());
                        if (!captured.await(5, TimeUnit.SECONDS))
                            throw new IllegalStateException("Tiempo agotado capturando " + out);
                        progress.accept("Capturada: " + out.getFileName());
                    }
                }
            }
        } finally {
            client.shutdown();
            frame.dispose();
        }
    }

    private BatchCaptures() {}
}
