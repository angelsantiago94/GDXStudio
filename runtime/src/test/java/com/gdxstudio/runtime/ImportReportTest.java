package com.gdxstudio.runtime;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3NativesLoader;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImportReportTest {
    private static boolean nativesLoaded;

    private static void installHeadless() {
        if (Gdx.files == null) {
            Gdx.files = new HeadlessFiles();
            Gdx.graphics = new MockGraphics();
            Gdx.gl = (GL20) java.lang.reflect.Proxy.newProxyInstance(
                    ImportReportTest.class.getClassLoader(), new Class<?>[]{GL20.class},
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

    private static Skin testSkin() {
        installHeadless();
        Skin skin = new Skin();
        BitmapFont font = new BitmapFont();
        skin.add("default", font);
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        TextureRegionDrawable drawable =
                new TextureRegionDrawable(new Texture(pixmap));
        pixmap.dispose();
        Label.LabelStyle labelStyle = new Label.LabelStyle();
        labelStyle.font = font;
        skin.add("default", labelStyle);
        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.font = font;
        buttonStyle.up = drawable;
        buttonStyle.down = drawable;
        buttonStyle.over = drawable;
        skin.add("default", buttonStyle);
        CheckBox.CheckBoxStyle checkStyle = new CheckBox.CheckBoxStyle();
        checkStyle.font = font;
        checkStyle.checkboxOff = drawable;
        checkStyle.checkboxOn = drawable;
        skin.add("default", checkStyle);
        return skin;
    }

    private static TextureRegionDrawable whiteDrawable() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        TextureRegionDrawable drawable = new TextureRegionDrawable(new Texture(pixmap));
        pixmap.dispose();
        return drawable;
    }

    @Test
    void cleanTableProducesEmptyReport() {
        Skin skin = testSkin();
        Table table = new Table(skin);
        table.add(new Label("Hola", skin)).row();
        table.add(new TextButton("Ok", skin));
        StageCapture.CaptureResult capture = new StageCapture().captureRoot(table);
        ImportReport report = ImportReport.analyzeRoot(table, skin, capture);
        assertTrue(report.isEmpty(), report.toText());
    }

    @Test
    void reportsAbsoluteLayoutHiddenAndUnnamedDrawable() {
        Skin skin = testSkin();
        Group group = new Group();
        Image image = new Image(whiteDrawable());
        image.setBounds(10, 10, 32, 32);
        group.addActor(image);
        Label hidden = new Label("Oculto", skin);
        hidden.setVisible(false);
        group.addActor(hidden);
        group.addActor(new Actor());
        StageCapture.CaptureResult capture = new StageCapture().captureRoot(group);
        ImportReport report = ImportReport.analyzeRoot(group, skin, capture);
        assertTrue(hasKind(report, ImportReport.Kind.ABSOLUTE_LAYOUT), report.toText());
        assertTrue(hasKind(report, ImportReport.Kind.UNNAMED_DRAWABLE), report.toText());
        assertTrue(hasKind(report, ImportReport.Kind.HIDDEN_STATE), report.toText());
        assertTrue(hasKind(report, ImportReport.Kind.CUSTOM_WIDGET), report.toText());
    }

    @Test
    void reportsStyleCreatedInCode() {
        Skin skin = testSkin();
        Label.LabelStyle custom = new Label.LabelStyle();
        custom.font = new BitmapFont();
        custom.fontColor = Color.RED;
        Label label = new Label("Rojo", custom);
        Table table = new Table(skin);
        table.add(label);
        StageCapture.CaptureResult capture = new StageCapture().captureRoot(table);
        ImportReport report = ImportReport.analyzeRoot(table, skin, capture);
        assertTrue(hasKind(report, ImportReport.Kind.STYLE_IN_CODE), report.toText());
    }

    private static boolean hasKind(ImportReport report, ImportReport.Kind kind) {
        return report.entries().stream().anyMatch(e -> e.kind == kind);
    }
}
