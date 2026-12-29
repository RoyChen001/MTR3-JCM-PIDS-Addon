package com.jspids.data;

import net.minecraft.resources.ResourceLocation;

public class PIDSPresetEntry {
    public static final int DEFAULT_TEXT_COLOR = 0xFFFFFFFF;
    private static final ResourceLocation DEFAULT_THUMBNAIL = new ResourceLocation("jsblock:textures/gui/pids_preview_js.png");

    private final String id;
    private final ExtendedPIDSPreset preset;

    public PIDSPresetEntry(String id, ExtendedPIDSPreset preset) {
        this.id = id;
        this.preset = preset;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return preset.name == null || preset.name.isEmpty() ? id : preset.name;
    }

    public ExtendedPIDSPreset getPreset() {
        return preset;
    }

    public ResourceLocation getThumbnail() {
        if (preset.thumbnail != null) {
            return preset.thumbnail;
        }
        if (preset.image != null) {
            return preset.image;
        }
        return DEFAULT_THUMBNAIL;
    }

    public boolean hasThumbnail() {
        return true;
    }

    public int getTextColor() {
        return preset.color == null ? DEFAULT_TEXT_COLOR : (0xFF000000 | preset.color);
    }

    public boolean isRowHidden(int row) {
        return preset.visibility != null && row >= 0 && row < preset.visibility.length && preset.visibility[row];
    }

    public boolean typeAllowed(String pidsType) {
        return preset.allowsType(pidsType);
    }

    public boolean isBuiltin() {
        return preset.builtin;
    }

    public boolean isScriptPreset() {
        return preset.isScripted();
    }
}
