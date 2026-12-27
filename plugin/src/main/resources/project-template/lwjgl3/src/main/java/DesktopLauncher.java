package {{package}};

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/** Lanzador de escritorio generado por GdxStudio. */
public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("{{name}}");
        config.setWindowedMode(1280, 720);
        new Lwjgl3Application(new Main(), config);
    }
}
