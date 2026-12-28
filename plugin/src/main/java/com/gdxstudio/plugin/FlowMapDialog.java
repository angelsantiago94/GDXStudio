package com.gdxstudio.plugin;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Diálogo con el mapa visual de navegación entre pantallas (E2). */
public final class FlowMapDialog extends JDialog {
    public FlowMapDialog(Window owner, UiFlow.Flow flow) {
        super(owner, "Mapa de flujo", ModalityType.MODELESS);
        setLayout(new BorderLayout());
        JPanel canvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D graphics = (Graphics2D) g;
                graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int columns = Math.max(1, (int) Math.ceil(Math.sqrt(flow.screens().size())));
                java.util.Map<String, Point> positions = new java.util.HashMap<>();
                for (int i = 0; i < flow.screens().size(); i++) {
                    int x = 40 + (i % columns) * 220;
                    int y = 40 + (i / columns) * 120;
                    positions.put(flow.screens().get(i), new Point(x, y));
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(x, y, 160, 44);
                    graphics.setColor(Color.BLACK);
                    graphics.drawRect(x, y, 160, 44);
                    graphics.drawString(flow.screens().get(i), x + 10, y + 27);
                }
                for (UiFlow.Edge edge : flow.edges()) {
                    Point from = positions.get(edge.from());
                    Point to = positions.get(edge.to());
                    if (from == null || to == null) continue;
                    int x1 = from.x + 80, y1 = from.y + 44, x2 = to.x + 80, y2 = to.y;
                    graphics.setColor(flow.screens().contains(edge.to()) ? Color.BLUE : Color.RED);
                    graphics.drawLine(x1, y1, x2, y2);
                    graphics.drawString(edge.nodeId(), (x1 + x2) / 2 + 4, (y1 + y2) / 2);
                }
            }
        };
        canvas.setPreferredSize(new Dimension(720, 420));
        add(new JScrollPane(canvas), BorderLayout.CENTER);
        JTextArea broken = new JTextArea(String.join("\n", flow.brokenLinks()));
        broken.setEditable(false);
        broken.setForeground(Color.RED);
        if (!flow.brokenLinks().isEmpty()) add(new JScrollPane(broken), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }
}
