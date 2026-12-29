package com.jspids.fabric.mixin;

import com.jspids.compat.PIDSGeometryProvider;
import fabric.com.jsblock.render.RenderLCDPIDS;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = RenderLCDPIDS.class, remap = false)
public class MixinRenderLCDPIDS implements PIDSGeometryProvider {
    @Shadow @Final private float scale;
    @Shadow @Final private int maxArrivals;
    @Shadow @Final private float startX;
    @Shadow @Final private float startY;
    @Shadow @Final private float startZ;
    @Shadow @Final private boolean rotate90;
    @Shadow @Final private boolean showPlatforms;
    @Shadow @Final private float screenWidth;
    @Shadow @Final private float rotation;
    @Shadow @Final private int defaultTextColor;

    @Override public float jspids$getScale() { return scale; }
    @Override public float jspids$getStartX() { return startX; }
    @Override public float jspids$getStartY() { return startY; }
    @Override public float jspids$getStartZ() { return startZ; }
    @Override public boolean jspids$isRotate90() { return rotate90; }
    @Override public float jspids$getRotation() { return rotation; }
    @Override public int jspids$getDefaultTextColor() { return defaultTextColor; }
    @Override public int jspids$getMaxArrivals() { return maxArrivals; }
    @Override public boolean jspids$isLcd() { return true; }
    @Override public boolean jspids$showPlatforms() { return showPlatforms; }
    @Override public float jspids$getScreenWidth() { return screenWidth; }
}