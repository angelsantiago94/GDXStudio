package com.gdxstudio.capture;

import com.badlogic.gdx.scenes.scene2d.Stage;

/** Pantalla capturable: construye su Stage (con su Skin) para la captura. */
public interface CapturableScreen {
    Stage buildStage();
}
