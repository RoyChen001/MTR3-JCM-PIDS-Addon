package com.jspids.data;

import java.util.Locale;

/**
 * What one pixel of a pixelated PIDS panel is drawn as.
 */
public enum PixelShape {
    SQUARE,
    CIRCLE;

    public String configName() {
        return this == CIRCLE ? "circle" : "square";
    }

    public static PixelShape byName(String name) {
        if (name == null) {
            return null;
        }
        switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "square":
            case "squares":
            case "block":
            case "blocks":
            case "lcd":
            case "方块":
            case "像素方块":
                return SQUARE;
            case "circle":
            case "circles":
            case "round":
            case "dot":
            case "dots":
            case "dotmatrix":
            case "dot_matrix":
            case "点阵":
            case "圆形":
            case "点阵圆形":
                return CIRCLE;
            default:
                return null;
        }
    }
}
