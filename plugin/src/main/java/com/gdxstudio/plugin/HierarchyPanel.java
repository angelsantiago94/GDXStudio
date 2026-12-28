package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiNode;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.*;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DragGestureEvent;
import java.awt.dnd.DragGestureListener;
import java.awt.dnd.DragSource;
import java.awt.dnd.DragSourceDragEvent;
import java.awt.dnd.DragSourceDropEvent;
import java.awt.dnd.DragSourceEvent;
import java.awt.dnd.DragSourceListener;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDropEvent;

/** Jerarquía de nodos en árbol; la selección se sincroniza con el editor.
 *  Acepta sueltas de la paleta (añadir) y de nodos (mover). */
public final class HierarchyPanel extends JPanel {
    private final EditorState state;
    private final JTree tree;
    private boolean refreshing;

    public HierarchyPanel(EditorState state) {
        this.state = state;
        setLayout(new BorderLayout());
        tree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("vacío")));
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.addTreeSelectionListener(e -> {
            if (refreshing) return; // setModel/setSelectionPath de refresh()
            Object selected = tree.getLastSelectedPathComponent();
            if (selected instanceof DefaultMutableTreeNode node && node.getUserObject() instanceof UiNode uiNode)
                state.select(uiNode.id);
        });
        new DragSource().createDefaultDragGestureRecognizer(tree, DnDConstants.ACTION_MOVE,
                new DragGestureListener() {
                    @Override
                    public void dragGestureRecognized(DragGestureEvent e) {
                        Object selected = tree.getSelectionPath() == null ? null
                                : tree.getSelectionPath().getLastPathComponent();
                        if (selected instanceof DefaultMutableTreeNode node
                                && node.getUserObject() instanceof UiNode uiNode) {
                            e.startDrag(null, UiDrag.of(UiDrag.NODE, uiNode.id), new DragSourceListener() {
                                @Override public void dragEnter(DragSourceDragEvent e) {}
                                @Override public void dragOver(DragSourceDragEvent e) {}
                                @Override public void dragExit(DragSourceEvent e) {}
                                @Override public void dragDropEnd(DragSourceDropEvent e) {}
                                @Override public void dropActionChanged(DragSourceDragEvent e) {}
                            });
                        }
                    }
                });
        tree.setDropTarget(new DropTarget(tree, DnDConstants.ACTION_COPY_OR_MOVE, new DropTargetAdapter() {
            @Override
            public void drop(DropTargetDropEvent e) {
                try {
                    Transferable t = e.getTransferable();
                    TreePath target = tree.getPathForLocation(e.getLocation().x, e.getLocation().y);
                    if (target == null || !(target.getLastPathComponent() instanceof DefaultMutableTreeNode node)
                            || !(node.getUserObject() instanceof UiNode uiNode)) {
                        e.rejectDrop();
                        return;
                    }
                    if (t.isDataFlavorSupported(UiDrag.PALETTE)) {
                        state.addNodeUnder((String) t.getTransferData(UiDrag.PALETTE), uiNode.id);
                    } else if (t.isDataFlavorSupported(UiDrag.NODE)) {
                        state.moveNode((String) t.getTransferData(UiDrag.NODE), uiNode.id);
                    } else {
                        e.rejectDrop();
                        return;
                    }
                    e.dropComplete(true);
                } catch (Exception ex) {
                    e.rejectDrop();
                }
            }
        }));
        add(new JScrollPane(tree), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        refreshing = true;
        try {
            DefaultMutableTreeNode root = toTreeNode(state.document().root);
            tree.setModel(new DefaultTreeModel(root));
            for (int i = 0; i < tree.getRowCount(); i++) tree.expandRow(i);
            select(state.selectedNode() == null ? null : state.selectedNode().id);
        } finally {
            refreshing = false;
        }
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
