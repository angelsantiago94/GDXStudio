package com.gdxstudio.plugin;

import com.gdxstudio.runtime.WidgetRegistry;

import javax.swing.*;
import java.awt.*;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DragGestureEvent;
import java.awt.dnd.DragGestureListener;
import java.awt.dnd.DragSource;
import java.awt.dnd.DragSourceDragEvent;
import java.awt.dnd.DragSourceDropEvent;
import java.awt.dnd.DragSourceEvent;
import java.awt.dnd.DragSourceListener;

/** Paleta de widgets: clic añade bajo la selección; arrastrar suelta en jerarquía o lienzo. */
public final class PalettePanel extends JPanel {
    public PalettePanel(EditorState state) {
        setLayout(new GridLayout(0, 2, 4, 4));
        for (String type : WidgetRegistry.all().keySet()) {
            JButton button = new JButton(type);
            button.addActionListener(e -> state.addNode(type));
            new DragSource().createDefaultDragGestureRecognizer(button, DnDConstants.ACTION_COPY_OR_MOVE,
                    new DragGestureListener() {
                        @Override
                        public void dragGestureRecognized(DragGestureEvent e) {
                            e.startDrag(null, UiDrag.of(UiDrag.PALETTE, type), new DragSourceListener() {
                                @Override public void dragEnter(DragSourceDragEvent e) {}
                                @Override public void dragOver(DragSourceDragEvent e) {}
                                @Override public void dragExit(DragSourceEvent e) {}
                                @Override public void dragDropEnd(DragSourceDropEvent e) {}
                                @Override public void dropActionChanged(DragSourceDragEvent e) {}
                            });
                        }
                    });
            add(button);
        }
    }
}
