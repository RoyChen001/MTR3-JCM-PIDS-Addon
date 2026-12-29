package com.jspids.compat;

/**
 * Mixin-implemented geometry provider attached to official YJCM's {@code RenderRVPIDS} and
 * {@code RenderLCDPIDS} so the addon renderer can read their private layout fields directly.
 */
public interface PIDSGeometryProvider {
    float jspids$getScale();

    float jspids$getStartX();

    float jspids$getStartY();

    float jspids$getStartZ();

    boolean jspids$isRotate90();

    float jspids$getRotation();

    int jspids$getDefaultTextColor();

    int jspids$getMaxArrivals();

    boolean jspids$isLcd();

    boolean jspids$showPlatforms();

    float jspids$getScreenWidth();
}
