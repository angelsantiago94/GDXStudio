package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.actions.AlphaAction;
import com.badlogic.gdx.scenes.scene2d.actions.MoveByAction;
import com.badlogic.gdx.scenes.scene2d.actions.DelayAction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnimationsTest {
    private static final String V3 = """
            { "version": 3, "root": { "type": "Table", "id": "root", "rows": [
              [ { "type": "Label", "id": "title", "props": { "text": "Hola" },
                  "animations": [
                    { "type": "fadeIn", "duration": 0.8 },
                    { "type": "moveBy", "duration": 1.0, "delay": 0.2, "params": { "dx": 40, "dy": -20 } }
                  ] } ]
            ] } }
            """;

    @Test
    void parsesAndRoundTripsAnimations() {
        UiDocument doc = UiParser.parse(V3);
        assertEquals(3, doc.version);
        UiNode title = doc.root.rows.get(0).get(0);
        assertEquals(2, title.animations.size());
        assertEquals("fadeIn", title.animations.get(0).type);
        assertEquals(0.8, title.animations.get(0).duration);
        assertEquals(40, ((Number) title.animations.get(1).params.get("dx")).intValue());
        UiDocument reparsed = UiParser.parse(UiSerializer.serialize(doc));
        assertEquals(2, reparsed.root.rows.get(0).get(0).animations.size());
    }

    @Test
    void migratesV2ToV3() {
        UiDocument doc = UiParser.parse(V3.replace("\"version\": 3", "\"version\": 2"));
        assertEquals(3, doc.version);
        assertTrue(UiSerializer.serialize(doc).contains("\"version\": 3"));
    }

    @Test
    void buildsScene2dActions() {
        UiDocument doc = UiParser.parse(V3);
        UiAnimation fade = doc.root.rows.get(0).get(0).animations.get(0);
        assertInstanceOf(AlphaAction.class, AnimationApplier.toAction(fade));
        UiAnimation move = doc.root.rows.get(0).get(0).animations.get(1);
        // Con delay se envuelve en un DelayAction.
        assertInstanceOf(DelayAction.class, AnimationApplier.toAction(move));
        UiAnimation plain = new UiAnimation();
        plain.type = "moveBy";
        plain.params.put("dx", 10.0);
        plain.params.put("dy", 5.0);
        assertInstanceOf(MoveByAction.class, AnimationApplier.toAction(plain));
        UiAnimation unknown = new UiAnimation();
        unknown.type = "spin";
        assertThrows(UiException.class, () -> AnimationApplier.toAction(unknown));
    }
}
