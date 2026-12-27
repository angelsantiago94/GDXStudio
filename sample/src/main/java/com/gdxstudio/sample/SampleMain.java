package com.gdxstudio.sample;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.gdxstudio.runtime.UiLoader;
import com.gdxstudio.runtime.UiScreen;

import java.io.File;

/** Juego mínimo: carga ui/menu.ui.json con UiLoader y enlaza el botón en onReload. */
public class SampleMain extends ApplicationAdapter {
    private Stage stage;

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("GdxStudio Sample");
        config.setWindowedMode(1280, 720);
        new Lwjgl3Application(new SampleMain(), config);
    }

    @Override
    public void create() {
        stage = new Stage();
        Gdx.input.setInputProcessor(stage);
        Skin skin = buildSkin(findFont());
        UiScreen menu = UiLoader.load(Gdx.files.internal("ui/menu.ui.json"), skin);
        stage.addActor(menu.root());
        menu.onReload(ui -> {
            System.out.println("Sample: pantalla recargada");
            TextButton play = ui.find("play", TextButton.class);
            play.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    System.out.println("¡Jugar!");
                }
            });
        });
        menu.enableHotReload(true);
        System.out.println("Sample: menú cargado");
    }

    @Override
    public void render() {
        Gdx.gl.glClearColor(0.12f, 0.12f, 0.18f, 1f);
        Gdx.gl.glClear(Gdx.gl.GL_COLOR_BUFFER_BIT);
        stage.act();
        stage.draw();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    private Skin buildSkin(String fontPath) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(new FileHandle(fontPath));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 24;
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        Skin skin = new Skin();
        skin.add("default", font);
        TextureRegionDrawable up = solid(0.85f, 0.85f, 0.92f);
        TextureRegionDrawable down = solid(0.55f, 0.55f, 0.65f);
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = font;
        style.up = up;
        style.down = down;
        style.fontColor = Color.BLACK;
        skin.add("default", style);
        skin.add("default", new Label.LabelStyle(font, Color.BLACK));
        return skin;
    }

    private TextureRegionDrawable solid(float r, float g, float b) {
        Pixmap pix = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
        pix.setColor(r, g, b, 1f);
        pix.fill();
        TextureRegionDrawable drawable = new TextureRegionDrawable(new TextureRegion(new Texture(pix)));
        pix.dispose();
        return drawable;
    }

    private String findFont() {
        for (String candidate : new String[]{
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/TTF/DejaVuSans.ttf"}) {
            if (new File(candidate).exists()) return candidate;
        }
        throw new IllegalStateException("No se encontró una fuente .ttf del sistema");
    }
}
