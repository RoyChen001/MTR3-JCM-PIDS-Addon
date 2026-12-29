package com.jspids.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jspids.JspidsMod;
import com.jspids.render.ScriptedPIDSRenderer;
import com.jspids.script.ScriptEngine;
import mtr.mappings.Utilities;
import mtr.mappings.UtilitiesClient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Authoritative registry of all extended PIDS presets (both {@code jspids:builtin_pids_presets.json}
 * and every resource pack's {@code jsblock:joban_custom_resources.json}).
 */
public final class ExtendedPresetRegistry {
    public static final String YJCM_CUSTOM_RESOURCE_PATH = "jsblock:joban_custom_resources.json";
    public static final String ADDON_BUILTIN_RESOURCE_PATH = "jspids:builtin_pids_presets.json";

    public static final Map<String, ExtendedPIDSPreset> PRESETS = new LinkedHashMap<>();

    private ExtendedPresetRegistry() {
    }

    public static synchronized void reload(ResourceManager manager) {
        PRESETS.clear();
        ScriptEngine.reset();
        ScriptedPIDSRenderer.forgetReportedPanels();
        PackPixelation.reset();

        readResource(manager, ADDON_BUILTIN_RESOURCE_PATH, json -> loadPresetsObject(json, true));
        readResource(manager, YJCM_CUSTOM_RESOURCE_PATH, json -> loadPresetsObject(json, false));

        JspidsMod.LOGGER.info("[YJCM-PIDS] Loaded {} extended PIDS presets: {}", PRESETS.size(), String.join(", ", PRESETS.keySet()));
    }

    private static void loadPresetsObject(JsonObject jsonConfig, boolean defaultBuiltin) {
        try {
            PackPixelation.read(jsonConfig);

            if (!jsonConfig.has("pids_images") || !jsonConfig.get("pids_images").isJsonArray()) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Invalid preset json: \"pids_images\" must be an array.");
                return;
            }

            for (JsonElement jsonElement : jsonConfig.getAsJsonArray("pids_images")) {
                if (jsonElement == null || !jsonElement.isJsonObject()) {
                    continue;
                }
                final JsonObject obj = jsonElement.getAsJsonObject();
                if (!obj.has("id") || obj.get("id").isJsonNull()) {
                    continue;
                }
                final String id = obj.get("id").getAsString();
                try {
                    final ExtendedPIDSPreset preset = ExtendedPIDSPreset.fromJson(jsonElement);
                    if (defaultBuiltin && !obj.has("builtin")) {
                        preset.builtin = true;
                    }
                    if (preset.id == null || preset.id.isEmpty()) {
                        preset.id = id;
                    }
                    if (PRESETS.containsKey(id)) {
                        JspidsMod.LOGGER.info("[YJCM-PIDS] Overriding PIDS preset id '{}' with later pack entry.", id);
                    }
                    PRESETS.put(id, preset);
                } catch (Exception e) {
                    JspidsMod.LOGGER.warn("[YJCM-PIDS] Failed to parse preset '{}': {}", id, e.toString());
                }
            }
        } catch (Exception e) {
            JspidsMod.LOGGER.warn("[YJCM-PIDS] Failed to read preset JSON", e);
        }
    }

    private static void readResource(ResourceManager manager, String path, Consumer<JsonObject> callback) {
        if (manager == null) {
            return;
        }
        try {
            UtilitiesClient.getResources(manager, new ResourceLocation(path)).forEach(resource -> {
                try (InputStream stream = Utilities.getInputStream(resource)) {
                    final JsonElement parsed = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                    if (parsed != null && parsed.isJsonObject()) {
                        callback.accept(parsed.getAsJsonObject());
                    }
                } catch (Exception e) {
                    JspidsMod.LOGGER.warn("[YJCM-PIDS] Error parsing {}: {}", path, e.toString());
                }
                try {
                    Utilities.closeResource(resource);
                } catch (IOException e) {
                    JspidsMod.LOGGER.warn("[YJCM-PIDS] Error closing resource {}", path, e);
                }
            });
        } catch (Exception ignored) {
        }
    }

    public static ExtendedPIDSPreset getPreset(String id) {
        return id == null ? null : PRESETS.get(id);
    }

    public static List<PIDSPresetEntry> getBuiltInPresets() {
        final List<PIDSPresetEntry> presets = new ArrayList<>();
        for (Map.Entry<String, ExtendedPIDSPreset> entry : PRESETS.entrySet()) {
            if (entry.getValue().builtin) {
                presets.add(new PIDSPresetEntry(entry.getKey(), entry.getValue()));
            }
        }
        return presets;
    }

    public static List<PIDSPresetEntry> getCustomPresets() {
        final List<PIDSPresetEntry> presets = new ArrayList<>();
        final List<String> ids = new ArrayList<>();
        for (Map.Entry<String, ExtendedPIDSPreset> entry : PRESETS.entrySet()) {
            if (!entry.getValue().builtin) {
                ids.add(entry.getKey());
            }
        }
        Collections.sort(ids);
        for (String id : ids) {
            presets.add(new PIDSPresetEntry(id, PRESETS.get(id)));
        }
        return presets;
    }

    public static PIDSPresetEntry getPresetEntry(String id) {
        final ExtendedPIDSPreset preset = getPreset(id);
        return preset == null ? null : new PIDSPresetEntry(id, preset);
    }

    public static List<String> getPresetIds() {
        return new ArrayList<>(PRESETS.keySet());
    }
}
