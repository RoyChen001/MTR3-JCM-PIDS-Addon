package com.jspids.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * Abstraction layer between loader-agnostic addon code in {@code com.jspids.*} and official
 * Forgix-relocated YJCM classes ({@code fabric.com.jsblock.*} / {@code forge.com.jsblock.*}).
 *
 * <p>Each platform entrypoint registers its implementation before client or server interaction
 * occurs.</p>
 */
public interface YjcmBridge {

    YjcmBridge NOOP = new YjcmBridge() {
    };

    class Holder {
        private static volatile YjcmBridge instance = NOOP;
    }

    static YjcmBridge get() {
        return Holder.instance;
    }

    static void set(YjcmBridge bridge) {
        Holder.instance = bridge == null ? NOOP : bridge;
    }

    default boolean isJobanPidsTileEntity(BlockEntity entity) {
        return false;
    }

    default boolean isRVPidsTileEntity(BlockEntity entity) {
        return false;
    }

    default boolean isPids1ATileEntity(BlockEntity entity) {
        return entity instanceof PIDS1APresetHolder;
    }

    default boolean isHorizontalPidsBlock(BlockState state) {
        return false;
    }

    default BlockPos getCompanionPos(BlockState state, BlockPos pos) {
        return pos;
    }

    default boolean isRenderDisabled() {
        return false;
    }

    default boolean isDebugModeEnabled() {
        return false;
    }

    default String getJobanPresetId(BlockEntity entity) {
        return "";
    }

    default boolean getRVPidsHidePlatformNumber(BlockEntity entity) {
        return false;
    }

    default AutoSwitchData getAutoSwitchData(BlockEntity entity) {
        if (entity instanceof PIDS1APresetHolder holder) {
            return holder.jspids$getAutoSwitch();
        }
        return AutoSwitchData.EMPTY;
    }

    default int getMaxArrivals(BlockEntity entity) {
        return 4;
    }

    default void sendJobanPIDSConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                        Set<Long> platformIds, String presetID, AutoSwitchData autoSwitch) {
    }

    default void sendRVPIDSConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                     Set<Long> platformIds, boolean hidePlatformNumber, String presetID,
                                     AutoSwitchData autoSwitch) {
    }

    default void sendJobanPIDSConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                        Set<Long> platformIds, String presetID,
                                        boolean autoSwitchEnabled, String autoSwitchPreset,
                                        int autoSwitchCountdown, int autoSwitchDuration,
                                        boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                                        int depAutoSwitchCountdown, int depAutoSwitchDuration,
                                        boolean depAutoSwitchUntilClose) {
        sendJobanPIDSConfigC2S(pos1, pos2, messages, rowHidden, platformIds, presetID,
                new AutoSwitchData(autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                        depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration,
                        depAutoSwitchUntilClose));
    }

    default void sendRVPIDSConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                     Set<Long> platformIds, boolean hidePlatformNumber, String presetID,
                                     boolean autoSwitchEnabled, String autoSwitchPreset,
                                     int autoSwitchCountdown, int autoSwitchDuration,
                                     boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                                     int depAutoSwitchCountdown, int depAutoSwitchDuration,
                                     boolean depAutoSwitchUntilClose) {
        sendRVPIDSConfigC2S(pos1, pos2, messages, rowHidden, platformIds, hidePlatformNumber, presetID,
                new AutoSwitchData(autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                        depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration,
                        depAutoSwitchUntilClose));
    }
}
