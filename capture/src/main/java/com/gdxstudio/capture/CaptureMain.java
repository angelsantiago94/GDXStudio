package com.gdxstudio.capture;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.gdxstudio.runtime.ImportComparison;
import com.gdxstudio.runtime.ImportReport;
import com.gdxstudio.runtime.StageCapture;
import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiSerializer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Harness de captura (1.3 F1): ejecuta una pantalla en escritorio,
 * captura su Stage con {@link StageCapture} y escribe el .ui.json y un
 * informe de avisos. Propiedades: {@code capture.screen} (clase
 * {@link CapturableScreen}), {@code capture.out}, {@code capture.width},
 * {@code capture.height}.
 */
public final class CaptureMain {
    public static void main(String[] args) throws Exception {
        String screenClass = System.getProperty("capture.screen");
        String out = System.getProperty("capture.out");
        if (screenClass == null || out == null)
            throw new IllegalArgumentException("Faltan -Dcapture.screen y -Dcapture.out");
        String resolutions = System.getProperty("capture.resolutions", "1280x720");
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("GdxStudio capture");
        String[] first = resolutions.split(",")[0].split("x");
        config.setWindowedMode(Integer.parseInt(first[0]), Integer.parseInt(first[1]));
        new Lwjgl3Application(new CaptureListener(screenClass, Paths.get(out), resolutions), config);
    }

    private static final class CaptureListener extends ApplicationAdapter {
        private final String screenClass;
        private final Path out;
        private final int[][] resolutions;
        private int index;
        private boolean pendingResize;
        private UiDocument firstDocument;

        CaptureListener(String screenClass, Path out, String resolutions) {
            this.screenClass = screenClass;
            this.out = out;
            String[] parts = resolutions.split(",");
            this.resolutions = new int[parts.length][];
            for (int i = 0; i < parts.length; i++) {
                String[] wh = parts[i].split("x");
                this.resolutions[i] = new int[]{Integer.parseInt(wh[0]), Integer.parseInt(wh[1])};
            }
        }

        @Override
        public void render() {
            if (pendingResize) {
                pendingResize = false;
                return; // un frame para que el redimensionado surta efecto
            }
            try {
                captureAt(resolutions[index]);
            } catch (Exception e) {
                throw new RuntimeException("Captura fallida", e);
            }
            index++;
            if (index < resolutions.length) {
                Gdx.graphics.setWindowedMode(resolutions[index][0], resolutions[index][1]);
                pendingResize = true;
            } else {
                Gdx.app.exit();
            }
        }

        private void captureAt(int[] wh) throws Exception {
            CapturableScreen screen = (CapturableScreen) Class.forName(screenClass)
                    .getDeclaredConstructor().newInstance();
            Stage stage = screen.buildStage();
            StageCapture.CaptureResult result = new StageCapture().capture(stage);
            result.document.viewportWidth = wh[0];
            result.document.viewportHeight = wh[1];
            Path file = Paths.get(out.toString().replace(".ui.json", "-"
                    + wh[0] + "x" + wh[1] + ".ui.json"));
            Files.createDirectories(file.getParent());
            Files.writeString(file, UiSerializer.serialize(result.document));
            ImportReport importReport = ImportReport.analyze(stage, null, result);
            Files.writeString(Paths.get(file.toString() + ".report.txt"),
                    "Captura de " + screenClass + " a " + wh[0] + "x" + wh[1] + "\n"
                            + importReport.toText());
            if (firstDocument == null) {
                firstDocument = result.document;
            } else {
                ImportComparison comparison = ImportComparison.compare(firstDocument, result.document);
                Files.writeString(Paths.get(out.toString().replace(".ui.json",
                        "-comparison-" + wh[0] + "x" + wh[1] + ".txt")),
                        comparison.identical()
                                ? "Idéntica a la primera resolución."
                                : String.join("\n", comparison.differences));
            }
            Gdx.app.log("Capture", "Escrito " + file + " (" + importReport.entries().size() + " incidencias)");
        }
    }
}
