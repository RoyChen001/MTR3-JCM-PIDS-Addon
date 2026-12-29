package com.jspids.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jspids.JspidsMod;
import com.jspids.pids.PIDSLayout;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Extended PIDS preset carrying JCM 2.x scripting metadata, JSON component layouts, and
 * whole-screen pixelation declarations — stored independently from official YJCM's
 * {@code PIDSPreset} class so YJCM 1.2.12 stays unmodified.
 */
public class ExtendedPIDSPreset {
    public String id;
    public ResourceLocation image;
    public ResourceLocation thumbnail;
    public Integer color;
    public String font;
    private Int2IntArrayMap carLengthColorMap;
    public boolean[] visibility;
    public boolean customTextPushArrival;
    public boolean showWeather;
    public boolean showClock;
    public PIDSLayout layout;
    public String name;
    public boolean builtin;
    public int pixelScale = 1;
    public PixelShape pixelShape = null;
    public int[] pixelResolution = null;
    public int[] pixelDots = null;
    public List<String> scriptFiles = Collections.emptyList();
    public List<String> scriptTexts = Collections.emptyList();
    public JsonElement scriptInput = null;
    public List<String> blacklist = Collections.emptyList();

    public ExtendedPIDSPreset(ResourceLocation image, boolean showWeather, boolean showClock,
                              boolean customTextPushArrival, boolean[] visibility, Integer color,
                              String font, Int2IntArrayMap carLengthColorMap) {
        this.image = image;
        this.thumbnail = image;
        this.showWeather = showWeather;
        this.showClock = showClock;
        this.visibility = visibility;
        this.color = color;
        this.font = font;
        this.customTextPushArrival = customTextPushArrival;
        this.carLengthColorMap = carLengthColorMap;
    }

    public boolean isScripted() {
        return (scriptFiles != null && !scriptFiles.isEmpty()) || (scriptTexts != null && !scriptTexts.isEmpty());
    }

    public boolean hasLayout() {
        return layout != null;
    }

    public boolean allowsType(String pidsType) {
        return blacklist == null || pidsType == null || !blacklist.contains(pidsType);
    }

    public String displayName() {
        return name == null || name.isEmpty() ? id : name;
    }

    public static ExtendedPIDSPreset fromJson(JsonElement element) {
        final JsonObject presetObject = element.getAsJsonObject();
        boolean[] hideRowArray = new boolean[4];
        final boolean showWeather = !presetObject.has("showWeather") || presetObject.get("showWeather").getAsBoolean();
        final boolean showClock = !presetObject.has("showClock") || presetObject.get("showClock").getAsBoolean();
        final boolean customTextPushArrival = presetObject.has("customTextPushArrival") && presetObject.get("customTextPushArrival").getAsBoolean();

        String fonts = null;
        if (presetObject.has("fonts") && !presetObject.get("fonts").isJsonNull()) {
            fonts = presetObject.get("fonts").getAsString();
        } else if (presetObject.has("font") && !presetObject.get("font").isJsonNull()) {
            fonts = presetObject.get("font").getAsString();
        }

        final String hexColor = presetObject.has("color") && !presetObject.get("color").isJsonNull()
                ? presetObject.get("color").getAsString()
                : null;
        final JsonArray carLengthColor = presetObject.has("carLengthColor") && presetObject.get("carLengthColor").isJsonArray()
                ? presetObject.get("carLengthColor").getAsJsonArray()
                : null;
        final JsonArray hiddenRowList = presetObject.has("hideRow") && presetObject.get("hideRow").isJsonArray()
                ? presetObject.get("hideRow").getAsJsonArray()
                : null;
        final ResourceLocation background = presetObject.has("background") && !presetObject.get("background").isJsonNull()
                ? new ResourceLocation(presetObject.get("background").getAsString())
                : null;
        final ResourceLocation thumbnail = presetObject.has("thumbnail") && !presetObject.get("thumbnail").isJsonNull()
                ? new ResourceLocation(presetObject.get("thumbnail").getAsString())
                : background;

        Integer color = null;
        if (hexColor != null && !hexColor.isEmpty()) {
            try {
                final String cleaned = hexColor.startsWith("#") ? hexColor.substring(1) : hexColor;
                color = Integer.parseInt(cleaned, 16);
            } catch (NumberFormatException e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Ignoring invalid color '{}' in preset.", hexColor);
            }
        }

        if (hiddenRowList != null) {
            for (int i = 0; i < Math.min(hiddenRowList.size(), hideRowArray.length); i++) {
                hideRowArray[i] = hiddenRowList.get(i).getAsBoolean();
            }
        } else {
            hideRowArray = null;
        }

        Int2IntArrayMap carLengthColorMap = null;
        if (carLengthColor != null) {
            carLengthColorMap = new Int2IntArrayMap();
            for (int i = 0; i < carLengthColor.size(); i++) {
                final JsonElement colorElement = carLengthColor.get(i);
                if (colorElement != null && !colorElement.isJsonNull()) {
                    try {
                        final String cleaned = colorElement.getAsString();
                        carLengthColorMap.put(i, Integer.parseInt(cleaned.startsWith("#") ? cleaned.substring(1) : cleaned, 16));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        final ExtendedPIDSPreset preset = new ExtendedPIDSPreset(background, showWeather, showClock, customTextPushArrival, hideRowArray, color, fonts, carLengthColorMap);
        preset.thumbnail = thumbnail;
        preset.layout = PIDSLayout.fromJson(presetObject);
        preset.id = presetObject.has("id") && !presetObject.get("id").isJsonNull() ? presetObject.get("id").getAsString() : null;
        if (presetObject.has("name") && !presetObject.get("name").isJsonNull()) {
            preset.name = presetObject.get("name").getAsString();
        }
        preset.builtin = presetObject.has("builtin") && presetObject.get("builtin").getAsBoolean();
        preset.scriptFiles = readStringList(presetObject, "scriptFiles");
        preset.scriptTexts = readStringList(presetObject, "scriptTexts");
        if (presetObject.has("scriptInput")) {
            preset.scriptInput = presetObject.get("scriptInput");
        }
        preset.blacklist = readStringList(presetObject, "blacklist");

        if (presetObject.has("pixelScale")) {
            try {
                preset.pixelScale = presetObject.get("pixelScale").getAsInt();
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Preset {} has a pixelScale that is not a whole number; ignoring it.", preset.id);
            }
        }
        if (presetObject.has("pixelResolution")) {
            preset.pixelResolution = PackPixelation.parseResolution(presetObject.get("pixelResolution"), "preset " + preset.id + "'s pixelResolution");
        }
        if (presetObject.has("pixelDots")) {
            preset.pixelDots = PackPixelation.parseResolution(presetObject.get("pixelDots"), "preset " + preset.id + "'s pixelDots");
        }
        if (presetObject.has("pixelShape")) {
            try {
                final String declared = presetObject.get("pixelShape").getAsString();
                final PixelShape parsed = PixelShape.byName(declared);
                if (parsed == null) {
                    JspidsMod.LOGGER.warn("[YJCM-PIDS] Preset {} has unknown pixelShape \"{}\"; expected \"square\" or \"circle\".", preset.id, declared);
                } else {
                    preset.pixelShape = parsed;
                }
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Preset {} has a non-string pixelShape; ignoring it.", preset.id);
            }
        }
        return preset;
    }

    private static List<String> readStringList(JsonObject json, String key) {
        if (json == null || !json.has(key) || json.get(key).isJsonNull()) {
            return Collections.emptyList();
        }
        final JsonElement element = json.get(key);
        if (element.isJsonPrimitive()) {
            return Collections.singletonList(element.getAsString());
        }
        if (!element.isJsonArray()) {
            return Collections.emptyList();
        }
        final List<String> values = new ArrayList<>();
        for (JsonElement entry : element.getAsJsonArray()) {
            if (entry != null && !entry.isJsonNull()) {
                values.add(entry.getAsString());
            }
        }
        return Collections.unmodifiableList(values);
    }

    public Integer getCarColor(int car) {
        if (carLengthColorMap == null || !carLengthColorMap.containsKey(car - 1)) {
            return null;
        }
        return carLengthColorMap.get(car - 1);
    }
}
