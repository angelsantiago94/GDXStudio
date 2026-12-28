package com.gdxstudio.plugin;

import com.intellij.openapi.command.undo.UndoManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.gdxstudio.runtime.UiNode;
import com.gdxstudio.runtime.UiSerializer;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Editor visual .ui.json: Paleta, Jerarquía, lienzo, Inspector, Consola y Recursos. */
public final class UiEditorPanel extends JPanel {
    private static final String[][] RESOLUTIONS = {
            {"1280×720", "1280", "720"}, {"1920×1080", "1920", "1080"},
            {"800×600", "800", "600"}, {"854×480", "854", "480"}, {"2560×1440", "2560", "1440"}};

    private final Project project;
    private final VirtualFile file;
    private final EditorState state;
    private final RendererClient canvas;
    private final HierarchyPanel hierarchy;
    private final InspectorPanel inspector;
    private final ConsolePanel console;
    private final ResourcesPanel resources;
    private final JLabel status = new JLabel();
    private final javax.swing.Timer sendTimer;
    private final JComboBox<String> resolutionCombo = new JComboBox<>();
    private UiEditor editor;
    private String pendingPaletteDrop;

    public UiEditorPanel(Project project, VirtualFile file) {
        this.project = project;
        this.file = file;
        Path path = Path.of(file.getPath());
        this.state = new EditorState(path);
        state.setEditHook((before, after, label) ->
                UndoManager.getInstance(project).undoableActionPerformed(
                        new DocumentUndoableAction(state, before, after, label)));
        if (state.hasNewerRecovery()) {
            state.loadRecovery();
            consoleLog("Restaurada copia de recuperación más reciente que el archivo");
        }
        this.canvas = new RendererClient(this::onRendererEvent);
        this.hierarchy = new HierarchyPanel(state);
        this.inspector = new InspectorPanel(state);
        this.console = new ConsolePanel(state);
        this.resources = new ResourcesPanel(state, console);
        setLayout(new BorderLayout());

        JToolBar toolbar = new JToolBar();
        toolbar.add(new JButton(new AbstractAction("Guardar (Ctrl+S)") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { save(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Exportar a Java") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { exportToJava(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Renombrar id…") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { renameId(); }
        }));
        toolbar.addSeparator();
        toolbar.add(new JButton(new AbstractAction("Deshacer") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { undo(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Rehacer") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { redo(); }
        }));
        toolbar.addSeparator();
        toolbar.add(new JButton(new AbstractAction("Cortar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.cutSelected(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Copiar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.copySelected(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Pegar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.paste(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Duplicar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.duplicateSelected(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Eliminar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.deleteSelected(); }
        }));
        toolbar.addSeparator();
        for (String[] r : RESOLUTIONS) resolutionCombo.addItem(r[0]);
        resolutionCombo.setSelectedItem(resolutionLabel(state.document().viewportWidth, state.document().viewportHeight));
        resolutionCombo.addActionListener(e -> {
            String selected = (String) resolutionCombo.getSelectedItem();
            for (String[] r : RESOLUTIONS) {
                if (r[0].equals(selected)) {
                    state.setViewport(Integer.parseInt(r[1]), Integer.parseInt(r[2]));
                    canvas.sendResize(Integer.parseInt(r[1]), Integer.parseInt(r[2]));
                    return;
                }
            }
        });
        toolbar.add(resolutionCombo);
        JComboBox<String> viewportCombo = new JComboBox<>(new String[]{"fit", "extend", "screen", "stretch"});
        viewportCombo.setSelectedItem(state.document().viewportType == null ? "fit" : state.document().viewportType);
        viewportCombo.addActionListener(e ->
                state.setViewportType((String) viewportCombo.getSelectedItem()));
        toolbar.add(viewportCombo);
        JCheckBox debugLines = new JCheckBox("Líneas de depuración");
        debugLines.addActionListener(e -> canvas.setDebugLines(debugLines.isSelected()));
        toolbar.add(debugLines);
        JCheckBox testMode = new JCheckBox("Modo prueba");
        testMode.addActionListener(e -> canvas.setTestMode(testMode.isSelected()));
        toolbar.add(testMode);
        JCheckBox safeArea = new JCheckBox("Zonas seguras");
        safeArea.addActionListener(e -> canvas.setSafeArea(safeArea.isSelected()));
        toolbar.add(safeArea);
        JCheckBox testData = new JCheckBox("Datos de prueba");
        testData.addActionListener(e -> canvas.setTestData(testData.isSelected()));
        toolbar.add(testData);
        JCheckBox profiling = new JCheckBox("Indicadores GL");
        profiling.addActionListener(e -> canvas.setProfiling(profiling.isSelected()));
        toolbar.add(profiling);
        toolbar.add(new JButton(new AbstractAction("▶ Animaciones") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { canvas.playAnimations(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Mapa de flujo") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                try {
                    new FlowMapDialog(
                            javax.swing.SwingUtilities.getWindowAncestor(UiEditorPanel.this),
                            UiFlow.scan(java.nio.file.Path.of(file.getPath()).getParent())).setVisible(true);
                } catch (Exception ex) {
                    Messages.showErrorDialog(project, ex.getMessage(), "Mapa de flujo");
                }
            }
        }));
        toolbar.add(new JButton(new AbstractAction("Skin…") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                new SkinEditorDialog(
                        javax.swing.SwingUtilities.getWindowAncestor(UiEditorPanel.this),
                        java.nio.file.Path.of(file.getPath())).setVisible(true);
            }
        }));
        toolbar.addSeparator();
        JComboBox<String> localeCombo = new JComboBox<>();
        if (state.document().i18n != null) {
            for (String locale : state.document().i18n.locales.keySet()) localeCombo.addItem(locale);
            localeCombo.setSelectedItem(state.document().i18n.defaultLocale);
            localeCombo.addActionListener(e -> canvas.sendLocale((String) localeCombo.getSelectedItem()));
            toolbar.add(new JLabel("Idioma:"));
            toolbar.add(localeCombo);
        }
        JComboBox<String> orientationCombo = new JComboBox<>(new String[]{"auto", "portrait", "landscape"});
        orientationCombo.addActionListener(e -> canvas.sendOrientation((String) orientationCombo.getSelectedItem()));
        toolbar.add(new JLabel("Orientación:"));
        toolbar.add(orientationCombo);
        toolbar.addSeparator();
        toolbar.add(new JButton(new AbstractAction("Nueva pantalla") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { newScreen(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Desde plantilla…") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { newScreenFromTemplate(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Vista múltiple") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                new MultiViewDialog(
                        javax.swing.SwingUtilities.getWindowAncestor(UiEditorPanel.this),
                        () -> com.gdxstudio.runtime.UiSerializer.serialize(state.document()),
                        file.getName()).setVisible(true);
            }
        }));
        toolbar.add(new JButton(new AbstractAction("Duplicar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { duplicateScreen(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Renombrar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { renameScreen(); }
        }));
        toolbar.add(new JButton(new AbstractAction("Eliminar") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { deleteScreen(); }
        }));
        toolbar.addSeparator();
        toolbar.add(status);
        add(toolbar, BorderLayout.NORTH);

        JPanel left = new JPanel(new BorderLayout());
        left.add(new JScrollPane(new PalettePanel(state)), BorderLayout.NORTH);
        left.add(hierarchy, BorderLayout.CENTER);
        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, canvas);
        main.setDividerLocation(220);
        JSplitPane right = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, main, inspector);
        right.setDividerLocation(0.75);
        add(right, BorderLayout.CENTER);

        JTabbedPane south = new JTabbedPane();
        south.addTab("Consola", console);
        south.addTab("Recursos", resources);
        JSplitPane bottom = new JSplitPane(JSplitPane.VERTICAL_SPLIT, right, south);
        bottom.setDividerLocation(0.8);
        remove(right);
        add(bottom, BorderLayout.CENTER);

        sendTimer = new javax.swing.Timer(150, e -> {
            canvas.sendLoad(UiSerializer.serialize(state.document()), file.getName());
            for (String warning : com.gdxstudio.runtime.UiReview.review(state.document()))
                console.log("Revisión: " + warning);
        });
        sendTimer.setRepeats(false);
        state.addListener(new EditorState.Listener() {
            @Override public void onDocumentChanged() {
                hierarchy.refresh();
                inspector.refresh();
                resources.refresh();
                sendTimer.restart();
            }

            @Override public void onSelectionChanged(com.gdxstudio.runtime.UiNode node) {
                hierarchy.refresh();
                inspector.refresh();
                canvas.sendSelect(node == null ? null : node.id);
            }

            @Override public void onDirtyChanged(boolean dirty) {
                status.setText(dirty ? "● sin guardar" : "guardado");
            }
        });
        hierarchy.refresh();
        inspector.refresh();
        resources.refresh();
        canvas.sendLoad(UiSerializer.serialize(state.document()), file.getName());
        canvas.setPaletteDropHandler((type, point) -> {
            pendingPaletteDrop = type;
            canvas.sendMouseAt(point.x, point.y, true);
            canvas.sendMouseAt(point.x, point.y, false);
        });
        bindKeys();
        detectProject();
        startAssetWatcher();
    }

    private void startAssetWatcher() {
        Path assets = Path.of(file.getPath()).getParent();
        AssetWatcher watcher = new AssetWatcher(assets, changed ->
                javax.swing.SwingUtilities.invokeLater(() -> {
                    console.log("Asset cambiado: " + changed.getFileName() + " — vista previa actualizada");
                    canvas.sendLoad(UiSerializer.serialize(state.document()), file.getName());
                }));
        watcher.start();
    }

    public void setEditor(UiEditor editor) {
        this.editor = editor;
    }

    private void exportToJava() {
        try {
            Path root = Path.of(file.getPath()).getParent();
            while (root != null && !java.nio.file.Files.exists(root.resolve("settings.gradle")))
                root = root.getParent();
            if (root == null) {
                console.log("Exportar: no se encontró la raíz del proyecto (settings.gradle)");
                return;
            }
            String packageName = "com.gdxstudio.generated";
            ProjectConfig config = ProjectConfig.load(root);
            if (config != null && config.gamePackage != null) packageName = config.gamePackage;
            String baseName = Path.of(file.getName()).getFileName().toString().replaceFirst("\\.ui\\.json$", "");
            Path target = root.resolve("src/main/java").resolve(packageName.replace('.', '/'))
                    .resolve(capitalize(baseName) + "Ui.java");
            java.nio.file.Files.createDirectories(target.getParent());
            com.gdxstudio.export.CodeExporter.exportToFile(state.document(), packageName, target);
            console.log("Clase generada: " + target);
        } catch (Exception ex) {
            console.log("Exportar: " + ex.getMessage());
        }
    }

    private void renameId() {
        UiNode node = state.selectedNode();
        if (node == null || node.id == null) {
            console.log("Renombrar id: selecciona un nodo con id");
            return;
        }
        String newId = javax.swing.JOptionPane.showInputDialog(this,
                "Nuevo id para «" + node.id + "»:", node.id);
        if (newId == null || newId.isBlank() || newId.equals(node.id)) return;
        try {
            Path root = Path.of(file.getPath()).getParent();
            while (root != null && !java.nio.file.Files.exists(root.resolve("settings.gradle")))
                root = root.getParent();
            if (root == null) {
                console.log("Renombrar id: no se encontró la raíz del proyecto");
                return;
            }
            java.util.List<Path> changed = IdRenamer.rename(root, node.id, newId);
            console.log("Id renombrado: " + node.id + " -> " + newId + " en " + changed.size() + " ficheros");
            state.reload();
        } catch (Exception ex) {
            console.log("Renombrar id: " + ex.getMessage());
        }
    }

    private static String capitalize(String value) {
        return value.isEmpty() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private void undo() {
        if (editor != null) UndoManager.getInstance(project).undo(editor);
    }

    private void redo() {
        if (editor != null) UndoManager.getInstance(project).redo(editor);
    }

    private static String resolutionLabel(int w, int h) {
        for (String[] r : RESOLUTIONS)
            if (Integer.parseInt(r[1]) == w && Integer.parseInt(r[2]) == h) return r[0];
        return RESOLUTIONS[0][0];
    }

    private void bindKeys() {
        InputMap input = getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actions = getActionMap();
        input.put(KeyStroke.getKeyStroke("ctrl Z"), "undo");
        actions.put("undo", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { undo(); }
        });
        input.put(KeyStroke.getKeyStroke("ctrl Y"), "redo");
        actions.put("redo", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { redo(); }
        });
        input.put(KeyStroke.getKeyStroke("ctrl C"), "copy");
        actions.put("copy", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.copySelected(); }
        });
        input.put(KeyStroke.getKeyStroke("ctrl X"), "cut");
        actions.put("cut", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.cutSelected(); }
        });
        input.put(KeyStroke.getKeyStroke("ctrl V"), "paste");
        actions.put("paste", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.paste(); }
        });
        input.put(KeyStroke.getKeyStroke("ctrl D"), "duplicate");
        actions.put("duplicate", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.duplicateSelected(); }
        });
        input.put(KeyStroke.getKeyStroke("DELETE"), "delete");
        actions.put("delete", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { state.deleteSelected(); }
        });
    }

    private void consoleLog(String text) {
        console.log(text);
    }

    private void onRendererEvent(String event) {
        if (event.startsWith("SELECT ")) {
            String id = event.substring(7);
            if (pendingPaletteDrop != null) {
                String type = pendingPaletteDrop;
                pendingPaletteDrop = null;
                state.addNodeUnder(type, id);
            } else {
                state.select(id);
            }
        } else if (event.startsWith("ERROR ")) console.log("Renderer: " + event.substring(6));
    }

    private void detectProject() {
        Path root = ProjectConfig.findProjectRoot(state.file().getParent(), 6);
        if (root != null) {
            ProjectConfig config = ProjectConfig.load(root);
            if (config == null || config.assetsDir == null) {
                Path assets = ProjectConfig.detectAssetsDir(root);
                if (assets != null) {
                    config = new ProjectConfig();
                    config.assetsDir = root.relativize(assets).toString();
                    try {
                        config.save(root);
                        console.log("assets detectados: " + config.assetsDir);
                    } catch (IOException e) {
                        console.log("No se pudo guardar gdxstudio.json: " + e.getMessage());
                    }
                }
            }
        }
    }

    public void save() {
        try {
            state.save();
            file.refresh(true, false);
            status.setText("guardado");
        } catch (IOException e) {
            console.log("Error al guardar: " + e.getMessage());
        }
    }

    public boolean isDirty() {
        return state.isDirty();
    }

    public void dispose() {
        state.dispose();
        canvas.shutdown();
    }

    private void newScreen() {
        String name = Messages.showInputDialog(project, "Nombre de la pantalla (sin extensión):", "Nueva pantalla", null);
        if (name == null || name.isBlank()) return;
        try {
            Path created = ScreenManager.create(state.file().getParent(), name.trim());
            open(created);
        } catch (IOException e) {
            Messages.showErrorDialog(project, e.getMessage(), "Nueva pantalla");
        }
    }

    private void newScreenFromTemplate() {
        String template = (String) javax.swing.JOptionPane.showInputDialog(
                UiEditorPanel.this, "Plantilla:", "Nueva pantalla desde plantilla",
                javax.swing.JOptionPane.QUESTION_MESSAGE, null,
                ScreenTemplates.names().toArray(), ScreenTemplates.names().get(0));
        if (template == null) return;
        String name = Messages.showInputDialog(project, "Nombre de la pantalla (sin extensión):", "Nueva pantalla", null);
        if (name == null || name.isBlank()) return;
        try {
            open(ScreenTemplates.create(state.file().getParent(), template, name.trim()));
        } catch (IOException e) {
            Messages.showErrorDialog(project, e.getMessage(), "Nueva pantalla");
        }
    }

    private void duplicateScreen() {
        String name = Messages.showInputDialog(project, "Nombre de la copia:", "Duplicar pantalla", null);
        if (name == null || name.isBlank()) return;
        try {
            open(ScreenManager.duplicate(state.file(), name.trim()));
        } catch (IOException e) {
            Messages.showErrorDialog(project, e.getMessage(), "Duplicar pantalla");
        }
    }

    private void renameScreen() {
        String current = state.file().getFileName().toString().replace(ScreenManager.SUFFIX, "");
        String name = Messages.showInputDialog(project, "Nuevo nombre (actual: " + current + "):", "Renombrar pantalla", null);
        if (name == null || name.isBlank() || name.equals(current)) return;
        try {
            Path renamed = ScreenManager.rename(state.file(), name.trim());
            FileEditorManager.getInstance(project).closeFile(file);
            open(renamed);
        } catch (IOException e) {
            Messages.showErrorDialog(project, e.getMessage(), "Renombrar pantalla");
        }
    }

    private void deleteScreen() {
        int answer = Messages.showYesNoDialog(project,
                "¿Eliminar la pantalla " + state.file().getFileName() + "?", "Eliminar pantalla", Messages.getQuestionIcon());
        if (answer != Messages.YES) return;
        try {
            ScreenManager.delete(state.file());
            FileEditorManager.getInstance(project).closeFile(file);
        } catch (IOException e) {
            Messages.showErrorDialog(project, e.getMessage(), "Eliminar pantalla");
        }
    }

    private void open(Path path) {
        VirtualFile vf = LocalFileSystem.getInstance().refreshAndFindFileByIoFile(path.toFile());
        if (vf != null) FileEditorManager.getInstance(project).openFile(vf, true);
    }
}
