package com.gdxstudio.plugin;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Consola: errores y avisos; al pulsar una línea se selecciona el nodo afectado. */
public final class ConsolePanel extends JPanel {
    private static final class Entry {
        final String text;
        final String nodeId;

        Entry(String text, String nodeId) {
            this.text = text;
            this.nodeId = nodeId;
        }
    }

    private final EditorState state;
    private final JTextArea area = new JTextArea();
    private final List<Entry> entries = new ArrayList<>();

    public ConsolePanel(EditorState state) {
        this.state = state;
        setLayout(new BorderLayout());
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                try {
                    int line = area.getLineOfOffset(area.viewToModel(e.getPoint()));
                    if (line >= 0 && line < entries.size() && entries.get(line).nodeId != null)
                        state.select(entries.get(line).nodeId);
                } catch (javax.swing.text.BadLocationException ignored) {
                    // Clic fuera del texto.
                }
            }
        });
        add(new JScrollPane(area), BorderLayout.CENTER);
    }

    public void log(String text) {
        log(text, null);
    }

    public void log(String text, String nodeId) {
        entries.add(new Entry(text, nodeId));
        area.append(text + "\n");
    }
}
