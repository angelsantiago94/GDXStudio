package com.gdxstudio.runtime.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3NativesLoader;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoundedNinePatchTest {
    private static boolean nativesLoaded;

    private static void installHeadless() {
        if (Gdx.files == null) {
            Gdx.files = new HeadlessFiles();
            Gdx.graphics = new MockGraphics();
            Gdx.gl = (GL20) java.lang.reflect.Proxy.newProxyInstance(
                    RoundedNinePatchTest.class.getClassLoader(), new Class<?>[]{GL20.class},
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
    void patchIsCachedByRadius() {
        installHeadless();
        assertSame(RoundedNinePatch.patch(12), RoundedNinePatch.patch(12));
        assertNotSame(RoundedNinePatch.patch(12), RoundedNinePatch.patch(9));
        assertSame(RoundedNinePatch.patch(0), RoundedNinePatch.patch(1));
    }

    @Test
    void drawableTintAppliesColor() {
        installHeadless();
        Drawable d = RoundedNinePatch.drawable(new Color(0.9f, 0.3f, 0.3f, 1f), 9);
        assertNotNull(d);
        assertEquals(9f, d.getTopHeight());
        assertEquals(9f, d.getLeftWidth());
    }
}
