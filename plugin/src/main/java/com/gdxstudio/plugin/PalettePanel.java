package com.gdxstudio.plugin;

import com.gdxstudio.runtime.WidgetRegistry;

import javax.swing.*;
import java.awt.*;

/** Paleta de widgets: un botón por tipo registrado; al pulsar se añade bajo la selección. */
public final class PalettePanel extends JPanel {
    public PalettePanel(EditorState state) {
        setLayout(new GridLayout(0, 2, 4, 4));
        for (String type : WidgetRegistry.all().keySet()) {
            JButton button = new JButton(type);
            button.addActionListener(e -> state.addNode(type));
            add(button);
        }
    }
}
