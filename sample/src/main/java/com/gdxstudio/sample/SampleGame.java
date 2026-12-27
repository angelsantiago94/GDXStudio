package com.gdxstudio.sample;

import com.badlogic.gdx.ApplicationAdapter;
import com.gdxstudio.runtime.RuntimeInfo;

/** Juego mínimo de integración; la fase 1 lo carga desde .ui.json. */
public class SampleGame extends ApplicationAdapter {
    @Override
    public void create() {
        System.out.println("GdxStudio sample, runtime " + RuntimeInfo.VERSION);
    }
}
