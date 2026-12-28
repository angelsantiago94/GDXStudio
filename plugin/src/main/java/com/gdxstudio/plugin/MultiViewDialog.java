package com.gdxstudio.plugin;

import javax.swing.*;
import java.awt.*;
import java.util.function.Supplier;

/** Vista múltiple (C3): la misma pantalla en hasta tres resoluciones a la vez. */
public final class MultiViewDialog extends JDialog {
    private static final String[][] RESOLUTIONS = {
            {"1280x720", "1280", "720"}, {"720x1280", "720", "1280"},
            {"1920x1080", "1920", "1080"}, {"800x600", "800", "600"}};

    public MultiViewDialog(Window owner, Supplier<String> jsonSupplier, String fileName) {
        super(owner, "Vista múltiple", ModalityType.MODELESS);
        setLayout(new BorderLayout());
        JPanel grid = new JPanel(new GridLayout(1, 3, 8, 8));
        RendererClient[] clients = new RendererClient[3];
        for (int i = 0; i < 3; i++) {
            JPanel cell = new JPanel(new BorderLayout());
            JComboBox<String> combo = new JComboBox<>();
            for (String[] r : RESOLUTIONS) combo.addItem(r[0]);
            combo.setSelectedIndex(i % RESOLUTIONS.length);
            RendererClient client = new RendererClient(event -> { /* solo fotogramas */ });
            clients[i] = client;
            combo.addActionListener(e -> {
                String[] selected = RESOLUTIONS[combo.getSelectedIndex()];
                client.sendResize(Integer.parseInt(selected[1]), Integer.parseInt(selected[2]));
                client.sendLoad(jsonSupplier.get(), fileName);
            });
            cell.add(combo, BorderLayout.NORTH);
            cell.add(client, BorderLayout.CENTER);
            grid.add(cell);
        }
        add(grid, BorderLayout.CENTER);
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(e -> {
            for (RendererClient client : clients) client.sendLoad(jsonSupplier.get(), fileName);
        });
        add(refresh, BorderLayout.SOUTH);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                for (RendererClient client : clients) client.shutdown();
            }
        });
        setSize(1600, 520);
        setLocationRelativeTo(owner);
        // Primera carga tras arrancar los renderers.
        new javax.swing.Timer(800, e -> {
            for (int i = 0; i < clients.length; i++) {
                String[] selected = RESOLUTIONS[i % RESOLUTIONS.length];
                clients[i].sendResize(Integer.parseInt(selected[1]), Integer.parseInt(selected[2]));
                clients[i].sendLoad(jsonSupplier.get(), fileName);
            }
            ((javax.swing.Timer) e.getSource()).stop();
        }).start();
    }
}
