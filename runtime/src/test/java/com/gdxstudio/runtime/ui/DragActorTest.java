package com.gdxstudio.runtime.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3NativesLoader;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiLoader;
import com.gdxstudio.runtime.UiParser;
import com.gdxstudio.runtime.UiScreen;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DragActorTest {
    private static boolean nativesLoaded;

    private static void installHeadless() {
        if (Gdx.files == null) {
            Gdx.files = new HeadlessFiles();
            Gdx.graphics = new MockGraphics();
            Gdx.gl = (GL20) java.lang.reflect.Proxy.newProxyInstance(
                    DragActorTest.class.getClassLoader(), new Class<?>[]{GL20.class},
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
        com.badlogic.gdx.graphics.g2d.BitmapFont font = new com.badlogic.gdx.graphics.g2d.BitmapFont();
        skin.add("default", font);
        Label.LabelStyle labelStyle = new Label.LabelStyle();
        labelStyle.font = font;
        skin.add("default", labelStyle);
        return skin;
    }

    @Test
    void dragMovesActorByPointerDelta() {
        installHeadless();
        Group group = new Group();
        Image image = new Image(RoundedNinePatch.drawable(Color.WHITE, 4));
        image.setBounds(10, 10, 32, 32);
        group.addActor(image);
        DragActor drag = new DragActor();
        image.addListener(drag);
        InputEvent event = new InputEvent();
        event.setTarget(image);
        event.setListenerActor(image);
        assertTrue(drag.touchDown(event, 16, 16, 0, 0));
        drag.touchDragged(event, 26, 6, 0);
        assertEquals(20f, image.getX(), 0.001f);
        assertEquals(0f, image.getY(), 0.001f);
    }

    @Test
    void loaderAttachesDragActorWhenDraggable() {
        Skin skin = testSkin();
        UiDocument doc = UiParser.parse("{ \"version\": 3, \"root\": { \"type\": \"Stack\", "
                + "\"id\": \"root\", \"children\": ["
                + "{ \"type\": \"Label\", \"id\": \"card\", \"props\": { \"text\": \"Carta\", \"draggable\": true } },"
                + "{ \"type\": \"Label\", \"id\": \"fixed\", \"props\": { \"text\": \"Fija\" } } ] } }");
        UiScreen screen = UiLoader.build(doc, skin);
        assertTrue(hasDragListener(screen.find("card", Label.class)));
        assertFalse(hasDragListener(screen.find("fixed", Label.class)));
    }

    private static boolean hasDragListener(Actor actor) {
        for (com.badlogic.gdx.scenes.scene2d.EventListener listener : actor.getListeners())
            if (listener instanceof DragActor) return true;
        return false;
    }
}
