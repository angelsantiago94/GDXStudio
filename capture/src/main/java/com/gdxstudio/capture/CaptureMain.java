package com.gdxstudio.capture;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.gdxstudio.runtime.ImportReport;
import com.gdxstudio.runtime.StageCapture;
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
        int width = Integer.parseInt(System.getProperty("capture.width", "1280"));
        int height = Integer.parseInt(System.getProperty("capture.height", "720"));
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("GdxStudio capture");
        config.setWindowedMode(width, height);
        new Lwjgl3Application(new CaptureListener(screenClass, Paths.get(out)), config);
    }

    private static final class CaptureListener extends ApplicationAdapter {
        private final String screenClass;
        private final Path out;
        private boolean done;

        CaptureListener(String screenClass, Path out) {
            this.screenClass = screenClass;
            this.out = out;
        }

        @Override
        public void render() {
            if (done) return;
            done = true;
            try {
                CapturableScreen screen = (CapturableScreen) Class.forName(screenClass)
                        .getDeclaredConstructor().newInstance();
                Stage stage = screen.buildStage();
                StageCapture.CaptureResult result = new StageCapture().capture(stage);
                Files.createDirectories(out.getParent());
                Files.writeString(out, UiSerializer.serialize(result.document));
                Path report = Paths.get(out.toString() + ".report.txt");
                // Sin Skin conocida: el chequeo de estilos queda fuera (F2
                // lo cubre cuando la pantalla expone su Skin).
                ImportReport importReport = ImportReport.analyze(stage, null, result);
                Files.writeString(report, "Captura de " + screenClass + "\n"
                        + importReport.toText());
                Gdx.app.log("Capture", "Escrito " + out + " (" + importReport.entries().size() + " incidencias)");
            } catch (Exception e) {
                throw new RuntimeException("Captura fallida", e);
            } finally {
                Gdx.app.exit();
            }
        }
    }
}
