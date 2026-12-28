package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3NativesLoader;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StageCaptureTest {
    private static boolean nativesLoaded;

    private static void installHeadless() {
        if (Gdx.files == null) {
            Gdx.files = new HeadlessFiles();
            Gdx.graphics = new MockGraphics();
            // GL20 por proxy: devuelve valores por defecto (suficiente para
            // crear Texturas/BitmapFont sin contexto gráfico real).
            Gdx.gl = (GL20) java.lang.reflect.Proxy.newProxyInstance(
                    StageCaptureTest.class.getClassLoader(), new Class<?>[]{GL20.class},
                    (proxy, method, args) -> {
                        // Consultas de estado de shader/programa: marcar éxito.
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
        com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(1, 1,
                com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pixmap.setColor(com.badlogic.gdx.graphics.Color.WHITE);
        pixmap.fill();
        com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable drawable =
                new com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(
                        new com.badlogic.gdx.graphics.Texture(pixmap));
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

    @Test
    void capturesTableWithWidgetsAndCellProps() {
        Skin skin = testSkin();
        Table table = new Table(skin);
        Label title = new Label("Menú", skin);
        title.setName("titulo");
        table.add(title).colspan(2).padBottom(8).row();
        TextButton play = new TextButton("Jugar", skin);
        play.setName("btn_jugar");
        table.add(play).expandX().fillX();
        CheckBox music = new CheckBox("Música", skin);
        music.setChecked(true);
        table.add(music);
        StageCapture.CaptureResult result = new StageCapture().captureRoot(table);
        UiDocument doc = result.document;
        assertTrue(result.warnings.isEmpty(), String.join(", ", result.warnings));
        assertEquals(3, doc.version);
        assertEquals("Table", doc.root.type);
        assertEquals(2, doc.root.rows.size());
        UiNode titleNode = doc.root.rows.get(0).get(0);
        assertEquals("titulo", titleNode.id);
        assertEquals("Menú", titleNode.props.get("text"));
        assertEquals(2, titleNode.cell.get("colspan"));
        assertEquals(8, titleNode.cell.get("padBottom"));
        UiNode playNode = doc.root.rows.get(1).get(0);
        assertEquals("btn_jugar", playNode.id);
        assertEquals("Jugar", playNode.props.get("text"));
        assertEquals(true, playNode.cell.get("expandX"));
        UiNode musicNode = doc.root.rows.get(1).get(1);
        assertEquals("Música", musicNode.props.get("text"));
        assertEquals(true, musicNode.props.get("checked"));

        // La captura se puede serializar y volver a parsear sin pérdidas.
        UiDocument reparsed = UiParser.parse(UiSerializer.serialize(doc));
        assertEquals("btn_jugar", reparsed.root.rows.get(1).get(0).id);
    }

    @Test
    void unknownActorBecomesCustomTypeWithWarning() {
        Actor actor = new Actor() {
            @Override public String toString() { return "Propio"; }
        };
        StageCapture.CaptureResult result = new StageCapture().captureRoot(actor);
        assertEquals("Actor", result.document.root.type);
        assertFalse(result.warnings.isEmpty());
    }

    @Test
    void idsAreUniqueWhenNamesRepeat() {
        Skin skin = testSkin();
        Table table = new Table(skin);
        Label first = new Label("A", skin);
        first.setName("dup");
        Label second = new Label("B", skin);
        second.setName("dup");
        table.add(first).row();
        table.add(second);
        StageCapture.CaptureResult result = new StageCapture().captureRoot(table);
        assertEquals("dup", result.document.root.rows.get(0).get(0).id);
        assertEquals("dup_2", result.document.root.rows.get(1).get(0).id);
    }
}
