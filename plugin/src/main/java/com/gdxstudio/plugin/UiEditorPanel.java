package com.gdxstudio.plugin;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.CommandProcessor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.gdxstudio.runtime.UiSerializer;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Editor visual .ui.json: Paleta, Jerarquía, lienzo, Inspector, Consola y Recursos. */
public final class UiEditorPanel extends JPanel {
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

    public UiEditorPanel(Project project, VirtualFile file) {
        this.project = project;
        this.file = file;
        Path path = Path.of(file.getPath());
        this.state = new EditorState(path);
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
        toolbar.addSeparator();
        toolbar.add(new JButton(new AbstractAction("Nueva pantalla") {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { newScreen(); }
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

        sendTimer = new javax.swing.Timer(150, e -> canvas.sendLoad(UiSerializer.serialize(state.document())));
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
        canvas.sendLoad(UiSerializer.serialize(state.document()));
        detectProject();
    }

    private void consoleLog(String text) {
        console.log(text);
    }

    private void onRendererEvent(String event) {
        if (event.startsWith("SELECT ")) state.select(event.substring(7));
        else if (event.startsWith("ERROR ")) console.log("Renderer: " + event.substring(6));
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
