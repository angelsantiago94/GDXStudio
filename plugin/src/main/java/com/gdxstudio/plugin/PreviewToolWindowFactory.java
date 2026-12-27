package com.gdxstudio.plugin;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.ui.content.ContentManager;
import com.intellij.openapi.ui.SimpleToolWindowPanel;
import org.jetbrains.annotations.NotNull;

/** Abre la tool window de vista previa (fase 0). */
public class PreviewToolWindowFactory implements ToolWindowFactory {
    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        SimpleToolWindowPanel panel = new SimpleToolWindowPanel(true, true);
        panel.setContent(new PreviewPanel());
        ContentManager manager = toolWindow.getContentManager();
        Content content = ContentFactory.getInstance().createContent(panel, "", false);
        manager.addContent(content);
    }
}
