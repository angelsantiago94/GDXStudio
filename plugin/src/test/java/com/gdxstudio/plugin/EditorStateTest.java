package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EditorStateTest {
    @TempDir Path dir;
    EditorState state;
    final List<String> edits = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        Path file = dir.resolve("menu.ui.json");
        Files.writeString(file, """
                {"version": 1, "viewport": {"type": "extend", "width": 1280, "height": 720},
                 "root": {"type": "Table", "id": "root", "props": {"fillParent": true},
                          "rows": [[{"type": "Label", "id": "title", "props": {"text": "Mi juego"}}],
                                   [{"type": "TextButton", "id": "play", "props": {"text": "Jugar"}}]]}}
                """);
        state = new EditorState(file);
        state.setEditHook((before, after, label) -> edits.add(label));
    }

    @Test
    void addNodeUnderSelected() {
        state.select("root");
        state.addNode("Label");
        assertEquals(3, EditorState.allChildren(state.document().root).size());
        assertNotNull(state.selectedNode());
        assertTrue(state.isDirty());
        assertEquals(List.of("Añadir Label"), edits);
    }

    @Test
    void deleteSelectedRemovesAndSelectsParent() {
        state.select("play");
        state.deleteSelected();
        assertNull(EditorState.findById(state.document().root, "play"));
        assertEquals("root", state.selectedNode().id);
    }

    @Test
    void deleteRootIsNoOp() {
        state.select("root");
        state.deleteSelected();
        assertNotNull(EditorState.findById(state.document().root, "root"));
        assertTrue(edits.isEmpty());
    }

    @Test
    void duplicateRegeneratesIds() {
        state.select("play");
        state.duplicateSelected();
        List<UiNode> all = new ArrayList<>();
        collect(state.document().root, all);
        assertEquals(4, all.size());
        assertEquals(4, all.stream().map(n -> n.id).distinct().count());
        assertNotEquals("play", state.selectedNode().id);
        assertTrue(state.selectedNode().id.startsWith("textbutton"));
    }

    @Test
    void pasteTwiceProducesDistinctIds() {
        state.select("title");
        state.copySelected();
        state.select("root");
        state.paste();
        state.paste();
        List<UiNode> all = new ArrayList<>();
        collect(state.document().root, all);
        assertEquals(all.size(), all.stream().map(n -> n.id).distinct().count());
    }

    @Test
    void moveNodeBetweenParents() {
        state.select("root");
        state.addNode("Stack");
        String groupId = state.selectedNode().id;
        assertTrue(state.moveNode("play", groupId));
        assertEquals(groupId, state.findParent("play").id);
    }

    @Test
    void moveIntoDescendantRejected() {
        state.select("root");
        state.addNode("Stack");
        String groupId = state.selectedNode().id;
        assertFalse(state.moveNode("root", groupId));
    }

    @Test
    void setViewportChangesDocument() {
        state.setViewport(1920, 1080);
        assertEquals(1920, state.document().viewportWidth);
        assertEquals(1080, state.document().viewportHeight);
        assertEquals(List.of("Viewport 1920x1080"), edits);
    }

    @Test
    void setViewportTypeChangesDocument() {
        state.setViewportType("fit");
        assertEquals("fit", state.document().viewportType);
        assertEquals(List.of("Viewport fit"), edits);
    }

    @Test
    void snapshotRestoreRoundTrip() {
        state.select("play");
        String before = state.snapshot();
        state.deleteSelected();
        assertNull(EditorState.findById(state.document().root, "play"));
        state.restore(before);
        assertNotNull(EditorState.findById(state.document().root, "play"));
    }

    @Test
    void updatePropToDefaultRemovesKey() {
        UiNode title = EditorState.findById(state.document().root, "title");
        state.updateProp(title, "text", "Mi juego");
        assertTrue(title.props.containsKey("text"));
        state.updateProp(title, "text", "");
        assertFalse(title.props.containsKey("text"));
    }

    private static void collect(UiNode node, List<UiNode> out) {
        out.add(node);
        for (UiNode child : EditorState.allChildren(node)) collect(child, out);
    }
}
