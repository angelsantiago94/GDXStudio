package com.gdxstudio.runtime;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3NativesLoader;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StyleAndFontScaleTest {
    private static boolean nativesLoaded;

    private static void installHeadless() {
        if (Gdx.files == null) {
            Gdx.files = new HeadlessFiles();
            Gdx.graphics = new MockGraphics();
            Gdx.gl = (GL20) java.lang.reflect.Proxy.newProxyInstance(
                    StyleAndFontScaleTest.class.getClassLoader(), new Class<?>[]{GL20.class},
                    (proxy, method, args) -> {
                        if (args != null)
                            for (Object arg : args)
                                if (arg instanceof int[] && ((int[]) arg).length > 0)
                                    ((int[]) arg)[0] = 1;
                        Class<?> type = method.getReturnType();
                        if (type == int.class) return 1;
                        if (type == boolean.class) return false;
                        if (type == float.class) return 0f;
                        if (type == long.class) return 0L;
                        if (type == String.class) return "";
                        return null;
                    });
            Gdx.gl20 = Gdx.gl;
        }
        if (!nativesLoaded) {
            Lwjgl3NativesLoader.load();
            nativesLoaded = true;
        }
    }

    @Test
    void styleAndFontScaleAreApplied() {
        installHeadless();
        Skin skin = new Skin();
        BitmapFont font = new BitmapFont();
        skin.add("default", font);
        Label.LabelStyle labelStyle = new Label.LabelStyle();
        labelStyle.font = font;
        labelStyle.fontColor = Color.RED;
        skin.add("rojo", labelStyle);
        Label.LabelStyle defaultLabel = new Label.LabelStyle();
        defaultLabel.font = font;
        skin.add("default", defaultLabel);
        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.font = font;
        skin.add("coral", buttonStyle);
        TextButton.TextButtonStyle defaultButton = new TextButton.TextButtonStyle();
        defaultButton.font = font;
        skin.add("default", defaultButton);

        UiDocument doc = UiParser.parse("{ \"version\": 3, \"root\": { \"type\": \"Table\", "
                + "\"id\": \"root\", \"rows\": [["
                + "{ \"type\": \"Label\", \"id\": \"lbl\", \"props\": { \"text\": \"Hola\", \"style\": \"rojo\", \"fontScale\": 0.65 } },"
                + "{ \"type\": \"TextButton\", \"id\": \"btn\", \"props\": { \"text\": \"Ok\", \"style\": \"coral\", \"fontScale\": 0.7 } }"
                + "] ] } }");
        UiScreen screen = UiLoader.build(doc, skin);
        Label label = screen.find("lbl", Label.class);
        assertSame(labelStyle, label.getStyle());
        assertEquals(0.65f, label.getFontScaleX(), 0.001f);
        TextButton button = screen.find("btn", TextButton.class);
        assertSame(buttonStyle, button.getStyle());
        assertEquals(0.7f, button.getLabel().getFontScaleX(), 0.001f);
    }
}
