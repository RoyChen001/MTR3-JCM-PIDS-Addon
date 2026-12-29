package com.jspids.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jspids.JspidsMod;

import java.util.HashSet;
import java.util.Set;

/**
 * Pack-level {@code pixelation} block from {@code joban_custom_resources.json}.
 */
public final class PackPixelation {

    public static final int MAX_DOTS = 4096;

    private static boolean enabled = true;
    private static int scale = 1;
    private static PixelShape shape = PixelShape.SQUARE;
    private static int[] resolution = null;
    private static int[] dots = null;
    private static final Set<String> resolutionCorrections = new HashSet<>();

    private PackPixelation() {
    }

    public static void reset() {
        enabled = true;
        scale = 1;
        shape = PixelShape.SQUARE;
        resolution = null;
        dots = null;
    }

    public static void read(JsonObject packJson) {
        if (packJson == null || !packJson.has("pixelation") || !packJson.get("pixelation").isJsonObject()) {
            return;
        }
        final JsonObject block = packJson.getAsJsonObject("pixelation");

        if (block.has("enabled")) {
            try {
                enabled = block.get("enabled").getAsBoolean();
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixelation.enabled: not a boolean.");
            }
        }

        if (block.has("scale")) {
            try {
                final int declared = block.get("scale").getAsInt();
                if (declared < 1) {
                    JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixelation.scale {}: below 1.", declared);
                } else {
                    scale = declared;
                }
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixelation.scale: not a whole number.");
            }
        }

        if (block.has("shape")) {
            try {
                final String declared = block.get("shape").getAsString();
                final PixelShape parsed = PixelShape.byName(declared);
                if (parsed == null) {
                    JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixelation.shape \"{}\": expected \"square\" or \"circle\".", declared);
                } else {
                    shape = parsed;
                }
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixelation.shape: not a string.");
            }
        }

        if (block.has("resolution")) {
            resolution = parseResolution(block.get("resolution"), "pixelation.resolution");
        }

        if (block.has("dots")) {
            dots = parseResolution(block.get("dots"), "pixelation.dots");
        }

        JspidsMod.LOGGER.info("[YJCM-PIDS] Resource pack declares pixelation: enabled={} scale={} shape={}{}",
                enabled, scale, shape.configName(),
                resolution == null ? "" : " resolution=" + resolution[0] + "x" + resolution[1]);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static int scale() {
        return scale;
    }

    public static PixelShape shape() {
        return shape;
    }

    public static int[] resolution() {
        return resolution;
    }

    public static int[] dots() {
        return dots;
    }

    public static int[] packDotsFor(int[] presetDots) {
        if (!enabled) {
            return null;
        }
        return presetDots != null ? presetDots : dots;
    }

    public static int[] parseResolution(JsonElement element, String what) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        try {
            if (element.isJsonPrimitive()) {
                final int width = element.getAsInt();
                return width >= 1 ? new int[]{width, 0} : warnResolution(what);
            }
            if (element.isJsonArray()) {
                final JsonArray array = element.getAsJsonArray();
                if (array.size() == 0) {
                    return warnResolution(what);
                }
                final int width = array.get(0).getAsInt();
                final int height = array.size() >= 2 ? array.get(1).getAsInt() : 0;
                return width >= 1 ? new int[]{width, Math.max(0, height)} : warnResolution(what);
            }
            if (element.isJsonObject()) {
                final JsonObject object = element.getAsJsonObject();
                if (!object.has("width")) {
                    return warnResolution(what);
                }
                final int width = object.get("width").getAsInt();
                final int height = object.has("height") ? object.get("height").getAsInt() : 0;
                return width >= 1 ? new int[]{width, Math.max(0, height)} : warnResolution(what);
            }
        } catch (Exception e) {
            JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring {}: not a number, an array or an object.", what);
            return null;
        }
        return warnResolution(what);
    }

    private static int[] warnResolution(String what) {
        JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring {}: the width has to be at least 1 dot.", what);
        return null;
    }

    public static int[] targetSize(int canvasWidth, int canvasHeight, int pixelScale, int[] resolution) {
        if (resolution != null && resolution.length >= 1 && resolution[0] >= 1) {
            final int width = Math.min(resolution[0], MAX_DOTS);
            final int fromCanvas = Math.max(1, Math.round(width * (float) canvasHeight / canvasWidth));
            int height = resolution.length >= 2 && resolution[1] >= 1
                    ? Math.min(resolution[1], MAX_DOTS)
                    : fromCanvas;
            if (height != fromCanvas) {
                reportResolutionCorrection(canvasWidth, canvasHeight, width, height, fromCanvas);
                height = fromCanvas;
            }
            return new int[]{width, height};
        }
        if (pixelScale <= 1) {
            return null;
        }
        return new int[]{Math.max(1, canvasWidth / pixelScale), Math.max(1, canvasHeight / pixelScale)};
    }

    private static void reportResolutionCorrection(int canvasWidth, int canvasHeight, int width,
                                                   int requestedHeight, int corrected) {
        if (!resolutionCorrections.add(canvasWidth + "x" + canvasHeight + "@" + width + "x" + requestedHeight)) {
            return;
        }
        JspidsMod.LOGGER.warn("[PIDS pixelation] A resolution of {}x{} does not keep the canvas's {}x{} proportions; using {}x{} so the panel is not stretched. Reported once.",
                width, requestedHeight, canvasWidth, canvasHeight, width, corrected);
    }

    public static int[] packResolutionFor(int[] presetResolution) {
        if (!enabled) {
            return null;
        }
        return presetResolution != null ? presetResolution : resolution;
    }

    public static int packScaleFor(int presetScale) {
        if (!enabled) {
            return 1;
        }
        return presetScale > 1 ? presetScale : scale;
    }

    public static PixelShape packShapeFor(PixelShape presetShape) {
        return presetShape != null ? presetShape : shape;
    }
}
