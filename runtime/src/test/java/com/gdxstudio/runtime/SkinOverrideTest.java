package com.gdxstudio.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkinOverrideTest {
    @Test
    void convertsHexColors() {
        float[] rgb = SkinOverride.fromHex("#ff8000");
        assertEquals(1f, rgb[0], 0.001);
        assertEquals(0.50196f, rgb[1], 0.001);
        assertEquals(0f, rgb[2], 0.001);
        assertThrows(UiException.class, () -> SkinOverride.fromHex("#xyz"));
        assertThrows(UiException.class, () -> SkinOverride.fromHex("12345"));
    }

    @Test
    void roundTripsJson() {
        SkinOverride override = new SkinOverride();
        override.fontColor = "#112233";
        override.buttonUp = "#445566";
        override.buttonDown = "#778899";
        override.fontSize = 32;
        SkinOverride parsed = SkinOverride.fromJson(override.toJson());
        assertEquals("#112233", parsed.fontColor);
        assertEquals("#445566", parsed.buttonUp);
        assertEquals("#778899", parsed.buttonDown);
        assertEquals(32, parsed.fontSize);
    }
}
