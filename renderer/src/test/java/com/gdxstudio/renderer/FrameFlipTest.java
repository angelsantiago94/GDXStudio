package com.gdxstudio.renderer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class FrameFlipTest {
    @Test
    void flipsRowsVertically() {
        // 2x2 RGB: fila inferior (1,2,3, 4,5,6) llega primero de glReadPixels
        byte[] in = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12};
        byte[] expected = {7, 8, 9, 10, 11, 12, 1, 2, 3, 4, 5, 6};
        assertArrayEquals(expected, FrameFlip.flip(in, 2, 2));
    }
}
