package com.gdxstudio.capture.fixture;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.gdxstudio.capture.CapturableScreen;

/** Pantalla fixture de la primera prueba de F1: menú con widgets reales. */
public final class FixtureScreen implements CapturableScreen {
    @Override
    public Stage buildStage() {
        Skin skin = buildSkin();
        Stage stage = new Stage(new ScreenViewport());
        Table root = new Table(skin);
        root.setFillParent(true);
        Label title = new Label("Ajustes", skin);
        title.setName("titulo");
        root.add(title).colspan(2).padBottom(16).row();
        TextButton play = new TextButton("Jugar", skin);
        play.setName("btn_jugar");
        root.add(play).expandX().fillX().row();
        CheckBox music = new CheckBox("Música", skin);
        music.setName("chk_musica");
        music.setChecked(true);
        root.add(music).row();
        Slider volume = new Slider(0f, 100f, 1f, false, skin);
        volume.setName("slider_volumen");
        volume.setValue(70f);
        root.add(volume).expandX().fillX().row();
        SelectBox<String> quality = new SelectBox<>(skin);
        quality.setName("sel_calidad");
        quality.setItems("Baja", "Media", "Alta");
        quality.setSelectedIndex(1);
        root.add(quality).row();
        stage.addActor(root);
        return stage;
    }

    private static Skin buildSkin() {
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
        Slider.SliderStyle sliderStyle = new Slider.SliderStyle();
        sliderStyle.background = drawable;
        sliderStyle.knob = drawable;
        skin.add("default-horizontal", sliderStyle);
        SelectBox.SelectBoxStyle selectStyle = new SelectBox.SelectBoxStyle();
        selectStyle.font = font;
        selectStyle.background = drawable;
        selectStyle.fontColor = Color.WHITE;
        com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle listStyle =
                new com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle();
        listStyle.font = font;
        listStyle.fontColorSelected = Color.WHITE;
        listStyle.background = drawable;
        listStyle.selection = drawable;
        selectStyle.listStyle = listStyle;
        com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle scrollStyle =
                new com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle();
        scrollStyle.background = drawable;
        scrollStyle.vScroll = drawable;
        scrollStyle.hScroll = drawable;
        scrollStyle.vScrollKnob = drawable;
        scrollStyle.hScrollKnob = drawable;
        selectStyle.scrollStyle = scrollStyle;
        skin.add("default", selectStyle);
        return skin;
    }
}
