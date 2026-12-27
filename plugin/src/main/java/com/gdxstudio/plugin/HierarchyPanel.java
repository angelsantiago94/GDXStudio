package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiNode;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.*;

/** Jerarquía de nodos en árbol; la selección se sincroniza con el editor. */
public final class HierarchyPanel extends JPanel {
    private final EditorState state;
    private final JTree tree;

    public HierarchyPanel(EditorState state) {
        this.state = state;
        setLayout(new BorderLayout());
        tree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("vacío")));
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.addTreeSelectionListener(e -> {
            Object selected = tree.getLastSelectedPathComponent();
            if (selected instanceof DefaultMutableTreeNode node && node.getUserObject() instanceof UiNode uiNode)
                state.select(uiNode.id);
        });
        add(new JScrollPane(tree), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        DefaultMutableTreeNode root = toTreeNode(state.document().root);
        tree.setModel(new DefaultTreeModel(root));
        for (int i = 0; i < tree.getRowCount(); i++) tree.expandRow(i);
        select(state.selectedNode() == null ? null : state.selectedNode().id);
    }

    private void select(String id) {
        if (id == null) return;
        DefaultMutableTreeNode found = findById((DefaultMutableTreeNode) tree.getModel().getRoot(), id);
        if (found != null) tree.setSelectionPath(new TreePath(found.getPath()));
    }

    private DefaultMutableTreeNode findById(DefaultMutableTreeNode node, String id) {
        if (node.getUserObject() instanceof UiNode uiNode && id.equals(uiNode.id)) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode found = findById((DefaultMutableTreeNode) node.getChildAt(i), id);
            if (found != null) return found;
        }
        return null;
    }

    private DefaultMutableTreeNode toTreeNode(UiNode node) {
        DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(node);
        treeNode.setAllowsChildren(true);
        for (UiNode child : EditorState.allChildren(node)) treeNode.add(toTreeNode(child));
        return treeNode;
    }

    @Override
    public String toString() {
        return "Jerarquía";
    }
}
