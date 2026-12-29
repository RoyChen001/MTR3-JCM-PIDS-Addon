package com.jspids.screen;

import com.jspids.packet.JspidsPacketClient;
import net.minecraft.core.BlockPos;

import java.util.Set;

/**
 * Config screen for YJCM's {@code PIDS1A} block (which has no preset or auto-switch fields in
 * official YJCM 1.2.12). Saves via {@link JspidsPacketClient#sendPids1AConfigC2S}.
 */
public class PIDS1AConfigScreen extends PIDSScreen {

    public PIDS1AConfigScreen(BlockPos pos1, BlockPos pos2, int maxArrivals,
                              String[] messages, boolean[] rowHidden, Set<Long> platformIds,
                              String presetID,
                              boolean autoSwitchEnabled, String autoSwitchPreset,
                              int autoSwitchCountdown, int autoSwitchDuration,
                              boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                              int depAutoSwitchCountdown, int depAutoSwitchDuration,
                              boolean depAutoSwitchUntilClose) {
        super(pos1, pos2, maxArrivals, false, false,
                presetID == null || presetID.isEmpty() ? "pids_1a" : presetID,
                messages, rowHidden, platformIds,
                autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration,
                depAutoSwitchUntilClose);
    }

    @Override
    protected void onSave() {
        JspidsPacketClient.sendPids1AConfigC2S(
                pos1, pos2, collectCustomMessages(), collectRowHidden(), filteredPlatforms,
                presetId == null || presetId.isEmpty() ? "pids_1a" : presetId,
                isAutoSwitchEnabled(),
                getAutoSwitchPreset() == null ? "" : getAutoSwitchPreset(),
                getAutoSwitchCountdown(),
                getAutoSwitchDuration(),
                isDepAutoSwitchEnabled(),
                getDepAutoSwitchPreset() == null ? "" : getDepAutoSwitchPreset(),
                getDepAutoSwitchCountdown(),
                getDepAutoSwitchDuration(),
                isDepAutoSwitchUntilClose()
        );
    }
}
