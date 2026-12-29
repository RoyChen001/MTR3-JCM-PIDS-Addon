package com.jspids.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jspids.JspidsMod;
import com.jspids.compat.YjcmBridge;
import com.jspids.data.PackPixelation;
import com.jspids.data.PixelShape;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Addon client configuration stored separately from YJCM's {@code config/jsclient.json} at
 * {@code config/jspids.json}.
 */
public class AddonConfig {
    private static final String CONFIG_PATH = System.getProperty("user.dir") + "/config/jspids.json";

    private static boolean renderDisabled = false;
    private static boolean debugMode = false;
    private static boolean scriptErrorNotifications = true;
    private static boolean scriptDebugMode = false;
    private static boolean scriptRestrictionsDisabled = false;
    private static boolean skipScriptParsing = false;
    private static boolean scriptShowLogSource = false;
    private static boolean legacyConfigUi = false;

    public static final int MAX_PIXEL_SCALE = 8;

    private static final Map<String, Integer> pixelScaleByPreset = new LinkedHashMap<>();
    private static final Map<String, PixelShape> pixelShapeByPreset = new LinkedHashMap<>();
    private static PixelShape pixelShapeDefault = null;
    private static final Map<String, int[]> pixelResolutionByPreset = new LinkedHashMap<>();
    private static final Map<String, int[]> pixelDotsByPreset = new LinkedHashMap<>();

    public static void loadDefaults() {
        renderDisabled = false;
        debugMode = false;
        scriptErrorNotifications = true;
        scriptDebugMode = false;
        scriptRestrictionsDisabled = false;
        skipScriptParsing = false;
        scriptShowLogSource = false;
        legacyConfigUi = false;
    }

    public static void loadConfig() {
        final Path path = Paths.get(CONFIG_PATH);
        if (!Files.exists(path)) {
            JspidsMod.LOGGER.info("[YJCM-PIDS] Config file not found, generating config/jspids.json...");
            writeConfig();
            return;
        }

        JspidsMod.LOGGER.info("[YJCM-PIDS] Reading config/jspids.json...");
        try {
            final JsonObject jsonConfig = JsonParser.parseString(String.join("", Files.readAllLines(path))).getAsJsonObject();

            if (jsonConfig.has("renderDisabled")) {
                renderDisabled = jsonConfig.get("renderDisabled").getAsBoolean();
            }
            if (jsonConfig.has("debugMode")) {
                debugMode = jsonConfig.get("debugMode").getAsBoolean();
            }
            if (jsonConfig.has("scriptErrorNotifications")) {
                scriptErrorNotifications = jsonConfig.get("scriptErrorNotifications").getAsBoolean();
            }
            if (jsonConfig.has("scriptDebugMode")) {
                scriptDebugMode = jsonConfig.get("scriptDebugMode").getAsBoolean();
            }
            if (jsonConfig.has("skipScriptParsing")) {
                skipScriptParsing = jsonConfig.get("skipScriptParsing").getAsBoolean();
            }
            if (jsonConfig.has("legacyConfigUi")) {
                legacyConfigUi = jsonConfig.get("legacyConfigUi").getAsBoolean();
            }
            if (jsonConfig.has("scriptShowLogSource")) {
                scriptShowLogSource = jsonConfig.get("scriptShowLogSource").getAsBoolean();
            }
            if (jsonConfig.has("scriptRestrictionsDisabled")) {
                scriptRestrictionsDisabled = jsonConfig.get("scriptRestrictionsDisabled").getAsBoolean();
            }

            pixelScaleByPreset.clear();
            if (jsonConfig.has("pixelScaleByPreset") && jsonConfig.get("pixelScaleByPreset").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : jsonConfig.getAsJsonObject("pixelScaleByPreset").entrySet()) {
                    if (!entry.getValue().isJsonPrimitive()) {
                        continue;
                    }
                    try {
                        final int scale = entry.getValue().getAsInt();
                        if (scale >= 1) {
                            pixelScaleByPreset.put(entry.getKey(), Math.min(scale, MAX_PIXEL_SCALE));
                        }
                    } catch (Exception ignored) {
                        JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixel scale for preset {}: not a number.", entry.getKey());
                    }
                }
            }

            pixelShapeByPreset.clear();
            if (jsonConfig.has("pixelShapeByPreset") && jsonConfig.get("pixelShapeByPreset").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : jsonConfig.getAsJsonObject("pixelShapeByPreset").entrySet()) {
                    final PixelShape shape = readShape(entry.getValue(), "preset " + entry.getKey());
                    if (shape != null) {
                        pixelShapeByPreset.put(entry.getKey(), shape);
                    }
                }
            }
            pixelShapeDefault = jsonConfig.has("pixelShapeDefault")
                    ? readShape(jsonConfig.get("pixelShapeDefault"), "pixelShapeDefault")
                    : null;

            pixelDotsByPreset.clear();
            if (jsonConfig.has("pixelDotsByPreset") && jsonConfig.get("pixelDotsByPreset").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : jsonConfig.getAsJsonObject("pixelDotsByPreset").entrySet()) {
                    final int[] dots = PackPixelation.parseResolution(entry.getValue(), "pixelDotsByPreset." + entry.getKey());
                    if (dots != null) {
                        pixelDotsByPreset.put(entry.getKey(), dots);
                    }
                }
            }

            pixelResolutionByPreset.clear();
            if (jsonConfig.has("pixelResolutionByPreset") && jsonConfig.get("pixelResolutionByPreset").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : jsonConfig.getAsJsonObject("pixelResolutionByPreset").entrySet()) {
                    final int[] resolution = PackPixelation.parseResolution(entry.getValue(), "pixelResolutionByPreset." + entry.getKey());
                    if (resolution != null) {
                        pixelResolutionByPreset.put(entry.getKey(), resolution);
                    }
                }
            }
        } catch (Exception e) {
            JspidsMod.LOGGER.warn("[YJCM-PIDS] Failed reading config/jspids.json, rewriting defaults.", e);
            writeConfig();
        }
    }

    public static void writeConfig() {
        final JsonObject jsonConfig = new JsonObject();
        jsonConfig.addProperty("renderDisabled", renderDisabled);
        jsonConfig.addProperty("debugMode", debugMode);
        jsonConfig.addProperty("scriptErrorNotifications", scriptErrorNotifications);
        jsonConfig.addProperty("scriptDebugMode", scriptDebugMode);
        jsonConfig.addProperty("scriptRestrictionsDisabled", scriptRestrictionsDisabled);
        jsonConfig.addProperty("skipScriptParsing", skipScriptParsing);
        jsonConfig.addProperty("scriptShowLogSource", scriptShowLogSource);
        jsonConfig.addProperty("legacyConfigUi", legacyConfigUi);

        if (!pixelScaleByPreset.isEmpty()) {
            final JsonObject pixelScales = new JsonObject();
            pixelScaleByPreset.forEach(pixelScales::addProperty);
            jsonConfig.add("pixelScaleByPreset", pixelScales);
        }
        if (!pixelShapeByPreset.isEmpty()) {
            final JsonObject pixelShapes = new JsonObject();
            pixelShapeByPreset.forEach((k, v) -> pixelShapes.addProperty(k, v.configName()));
            jsonConfig.add("pixelShapeByPreset", pixelShapes);
        }
        if (pixelShapeDefault != null) {
            jsonConfig.addProperty("pixelShapeDefault", pixelShapeDefault.configName());
        }
        if (!pixelDotsByPreset.isEmpty()) {
            final JsonObject dotsJson = new JsonObject();
            pixelDotsByPreset.forEach((k, v) -> {
                final JsonArray pair = new JsonArray();
                pair.add(v[0]);
                pair.add(v[1]);
                dotsJson.add(k, pair);
            });
            jsonConfig.add("pixelDotsByPreset", dotsJson);
        }
        if (!pixelResolutionByPreset.isEmpty()) {
            final JsonObject resolutions = new JsonObject();
            pixelResolutionByPreset.forEach((k, v) -> {
                final JsonArray pair = new JsonArray();
                pair.add(v[0]);
                pair.add(v[1]);
                resolutions.add(k, pair);
            });
            jsonConfig.add("pixelResolutionByPreset", resolutions);
        }

        try {
            final Path path = Paths.get(CONFIG_PATH);
            Files.createDirectories(path.getParent());
            Files.write(path, Collections.singleton(new GsonBuilder().setPrettyPrinting().create().toJson(jsonConfig)));
        } catch (Exception e) {
            JspidsMod.LOGGER.warn("[YJCM-PIDS] Failed writing config/jspids.json", e);
        }
    }

    public static boolean getRenderDisabled() {
        return renderDisabled || YjcmBridge.get().isRenderDisabled();
    }

    public static boolean setRenderDisabled(boolean disabled) {
        renderDisabled = disabled;
        return renderDisabled;
    }

    public static boolean getDebugModeEnabled() {
        return debugMode || YjcmBridge.get().isDebugModeEnabled();
    }

    public static boolean setDebugMode(boolean enabled) {
        debugMode = enabled;
        return debugMode;
    }

    public static boolean isScriptErrorNotificationEnabled() {
        return scriptErrorNotifications;
    }

    public static boolean setScriptErrorNotification(boolean enabled) {
        scriptErrorNotifications = enabled;
        return scriptErrorNotifications;
    }

    public static boolean getScriptDebugMode() {
        return scriptDebugMode;
    }

    public static boolean setScriptDebugMode(boolean enabled) {
        scriptDebugMode = enabled;
        return scriptDebugMode;
    }

    public static boolean getLegacyConfigUi() {
        return legacyConfigUi;
    }

    public static boolean isLegacyConfigUi() {
        return legacyConfigUi;
    }

    public static void setLegacyConfigUi(boolean legacy) {
        legacyConfigUi = legacy;
    }

    public static boolean getSkipScriptParsing() {
        return skipScriptParsing;
    }

    public static void setSkipScriptParsing(boolean skip) {
        skipScriptParsing = skip;
    }

    public static boolean getDisableScriptRestrictions() {
        return scriptRestrictionsDisabled;
    }

    public static void setDisableScriptRestrictions(boolean disabled) {
        scriptRestrictionsDisabled = disabled;
    }

    public static boolean getScriptShowLogSource() {
        return scriptShowLogSource;
    }

    public static void setScriptShowLogSource(boolean enabled) {
        scriptShowLogSource = enabled;
    }

    public static boolean getScriptRestrictionsDisabled() {
        return scriptRestrictionsDisabled;
    }

    public static boolean setScriptRestrictionsDisabled(boolean disabled) {
        scriptRestrictionsDisabled = disabled;
        return scriptRestrictionsDisabled;
    }

    public static int getPixelScale(String presetId) {
        return presetId == null ? 1 : pixelScaleByPreset.getOrDefault(presetId, 1);
    }

    public static boolean hasPixelScaleEntry(String presetId) {
        return presetId != null && pixelScaleByPreset.containsKey(presetId);
    }

    public static int effectivePixelScale(String presetId, int packScale) {
        if (presetId != null && pixelScaleByPreset.containsKey(presetId)) {
            return pixelScaleByPreset.get(presetId);
        }
        if (packScale <= 1) {
            return 1;
        }
        return Math.min(packScale, MAX_PIXEL_SCALE);
    }

    public static int setPixelScale(String presetId, int scale) {
        if (presetId == null || presetId.isEmpty()) {
            return 1;
        }
        pixelScaleByPreset.put(presetId, scale <= 1 ? 1 : Math.min(scale, MAX_PIXEL_SCALE));
        writeConfig();
        return getPixelScale(presetId);
    }

    public static Map<String, Integer> getPixelScaleMap() {
        return Collections.unmodifiableMap(pixelScaleByPreset);
    }

    public static int[] getPixelResolution(String presetId) {
        return presetId == null ? null : pixelResolutionByPreset.get(presetId);
    }

    public static void setPixelResolution(String presetId, int[] resolution) {
        if (presetId == null || presetId.isEmpty()) {
            return;
        }
        if (resolution == null) {
            pixelResolutionByPreset.remove(presetId);
        } else {
            pixelResolutionByPreset.put(presetId, resolution);
        }
        writeConfig();
    }

    public static boolean hasPixelResolutionEntry(String presetId) {
        return presetId != null && pixelResolutionByPreset.containsKey(presetId);
    }

    public static int[] getPixelDots(String presetId) {
        return presetId == null ? null : pixelDotsByPreset.get(presetId);
    }

    public static void setPixelDots(String presetId, int[] dots) {
        if (presetId == null || presetId.isEmpty()) {
            return;
        }
        if (dots == null) {
            pixelDotsByPreset.remove(presetId);
        } else {
            pixelDotsByPreset.put(presetId, dots);
        }
        writeConfig();
    }

    public static boolean hasPixelDotsEntry(String presetId) {
        return presetId != null && pixelDotsByPreset.containsKey(presetId);
    }

    public static PixelShape effectivePixelShape(String presetId, PixelShape packShape) {
        if (presetId != null && pixelShapeByPreset.containsKey(presetId)) {
            return pixelShapeByPreset.get(presetId);
        }
        if (pixelShapeDefault != null) {
            return pixelShapeDefault;
        }
        return packShape != null ? packShape : PixelShape.SQUARE;
    }

    public static PixelShape setPixelShape(String presetId, PixelShape shape) {
        if (presetId == null || presetId.isEmpty()) {
            return shape != null ? shape : PixelShape.SQUARE;
        }
        if (shape == null) {
            pixelShapeByPreset.remove(presetId);
        } else {
            pixelShapeByPreset.put(presetId, shape);
        }
        writeConfig();
        return effectivePixelShape(presetId, null);
    }

    public static void setPixelShapeDefault(PixelShape shape) {
        pixelShapeDefault = shape;
        writeConfig();
    }

    public static PixelShape getPixelShapeDefault() {
        return pixelShapeDefault;
    }

    public static Map<String, PixelShape> getPixelShapeMap() {
        return Collections.unmodifiableMap(pixelShapeByPreset);
    }

    private static PixelShape readShape(JsonElement element, String what) {
        if (element == null || !element.isJsonPrimitive()) {
            JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixel shape for {}: not a string.", what);
            return null;
        }
        final String name = element.getAsString();
        final PixelShape shape = PixelShape.byName(name);
        if (shape == null) {
            JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring pixel shape for {}: \"{}\" is neither \"square\" nor \"circle\".", what, name);
        }
        return shape;
    }
}
