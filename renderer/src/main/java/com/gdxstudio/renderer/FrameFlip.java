package com.gdxstudio.renderer;

/** Invierte el orden de filas: glReadPixels entrega la fila inferior primero. */
public final class FrameFlip {
    private FrameFlip() {}

    public static byte[] flip(byte[] rgb, int width, int height) {
        byte[] out = new byte[rgb.length];
        int row = width * 3;
        for (int y = 0; y < height; y++) {
            System.arraycopy(rgb, (height - 1 - y) * row, out, y * row, row);
        }
        return out;
    }
}
