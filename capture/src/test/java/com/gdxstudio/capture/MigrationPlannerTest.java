package com.gdxstudio.capture;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiParser;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MigrationPlannerTest {
    private static UiDocument fixture() {
        return UiParser.parse("{ \"version\": 3, \"root\": { \"type\": \"Table\", \"id\": \"tbl\", "
                + "\"rows\": [[{ \"type\": \"TextButton\", \"id\": \"btn_jugar\", "
                + "\"props\": { \"text\": \"Jugar\" } }], "
                + "[{ \"type\": \"TextButton\", \"id\": \"btn_salir\", "
                + "\"props\": { \"text\": \"Salir\" } }]] } }");
    }

    @Test
    void generatesLoaderAndRebindsById() {
        MigrationPlanner.Plan plan = MigrationPlanner.plan(
                "io.angellsan94.personatro.ui", "MenuScreen", "ui/menu.ui.json",
                fixture(), Map.of("btn_jugar", "onJugar"), "class MenuScreen {}");
        assertTrue(plan.newSource.contains("UiLoader.load(Gdx.files.internal(\"ui/menu.ui.json\"), skin)"));
        assertTrue(plan.newSource.contains("screen.find(\"btn_jugar\", TextButton.class)"));
        assertTrue(plan.newSource.contains("onJugar()"));
        assertEquals(java.util.List.of("btn_salir"), plan.unboundIds);
        assertTrue(plan.diff.contains("-class MenuScreen {}"));
        assertTrue(plan.diff.contains("+public class MenuScreen {"));
    }

    @Test
    void diffOfIdenticalSourcesHasNoChanges() {
        String diff = MigrationPlanner.diff("a\nb\n", "a\nb\n");
        assertFalse(diff.lines().anyMatch(l -> l.startsWith("-") && !l.startsWith("---")));
        assertFalse(diff.lines().anyMatch(l -> l.startsWith("+") && !l.startsWith("+++")));
    }

    @Test
    void diffMarksReplacedLine() {
        String diff = MigrationPlanner.diff("viejo\n", "nuevo\n");
        assertTrue(diff.contains("-viejo"));
        assertTrue(diff.contains("+nuevo"));
    }
}
