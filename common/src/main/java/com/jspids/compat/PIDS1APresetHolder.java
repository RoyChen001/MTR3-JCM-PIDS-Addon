package com.jspids.compat;

/**
 * Mixin-implemented interface attached to official YJCM's {@code PIDS1A$TileEntityBlockPIDS1A}
 * so the addon can attach preset IDs and auto-switch settings without modifying YJCM.
 */
public interface PIDS1APresetHolder {
    String jspids$getPresetId();

    void jspids$setPresetId(String presetId);

    AutoSwitchData jspids$getAutoSwitch();

    void jspids$setAutoSwitch(AutoSwitchData autoSwitch);
}
