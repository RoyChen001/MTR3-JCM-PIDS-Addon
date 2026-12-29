package com.jspids.fabric;

import com.jspids.compat.AutoSwitchData;
import com.jspids.compat.PIDS1APresetHolder;
import com.jspids.compat.YjcmBridge;
import fabric.com.jsblock.block.BlockPIDSBaseHorizontal;
import fabric.com.jsblock.block.JobanPIDSBase;
import fabric.com.jsblock.block.PIDS1A;
import fabric.com.jsblock.block.PIDSRVBase;
import fabric.com.jsblock.client.ClientConfig;
import fabric.com.jsblock.packet.PacketClient;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

public final class FabricYjcmBridge implements YjcmBridge {

    @Override
    public boolean isJobanPidsTileEntity(BlockEntity entity) {
        return entity instanceof JobanPIDSBase.TileEntityBlockJobanPIDS;
    }

    @Override
    public boolean isRVPidsTileEntity(BlockEntity entity) {
        return entity instanceof PIDSRVBase.TileEntityBlockRVPIDS;
    }

    @Override
    public boolean isPids1ATileEntity(BlockEntity entity) {
        return entity instanceof PIDS1A.TileEntityBlockPIDS1A || entity instanceof PIDS1APresetHolder;
    }

    @Override
    public boolean isHorizontalPidsBlock(BlockState state) {
        return state != null && state.getBlock() instanceof BlockPIDSBaseHorizontal;
    }

    @Override
    public BlockPos getCompanionPos(BlockState state, BlockPos pos) {
        if (state != null && state.hasProperty(BlockPIDSBaseHorizontal.FACING)) {
            return pos.relative(state.getValue(BlockPIDSBaseHorizontal.FACING));
        }
        return pos;
    }

    @Override
    public boolean isRenderDisabled() {
        return ClientConfig.getRenderDisabled();
    }

    @Override
    public boolean isDebugModeEnabled() {
        return ClientConfig.getDebugModeEnabled();
    }

    @Override
    public String getJobanPresetId(BlockEntity entity) {
        if (entity instanceof JobanPIDSBase.TileEntityBlockJobanPIDS joban) {
            return joban.getPresetID() == null ? "" : joban.getPresetID();
        }
        if (entity instanceof PIDS1APresetHolder holder) {
            return holder.jspids$getPresetId();
        }
        return "";
    }

    @Override
    public boolean getRVPidsHidePlatformNumber(BlockEntity entity) {
        return entity instanceof PIDSRVBase.TileEntityBlockRVPIDS rv && rv.getHidePlatformNumber();
    }

    @Override
    public AutoSwitchData getAutoSwitchData(BlockEntity entity) {
        if (entity instanceof JobanPIDSBase.TileEntityBlockJobanPIDS joban) {
            return new AutoSwitchData(
                    joban.getAutoSwitchEnabled(), joban.getAutoSwitchPreset(),
                    joban.getAutoSwitchCountdown(), joban.getAutoSwitchDuration(),
                    joban.getDepAutoSwitchEnabled(), joban.getDepAutoSwitchPreset(),
                    joban.getDepAutoSwitchCountdown(), joban.getDepAutoSwitchDuration(),
                    joban.getDepAutoSwitchUntilClose()
            );
        }
        return YjcmBridge.super.getAutoSwitchData(entity);
    }

    @Override
    public int getMaxArrivals(BlockEntity entity) {
        if (entity instanceof JobanPIDSBase.TileEntityBlockJobanPIDS joban) {
            return joban.getMaxArrivals();
        }
        if (entity instanceof PIDS1A.TileEntityBlockPIDS1A pids1a) {
            return pids1a.getMaxArrivals();
        }
        return 4;
    }

    @Override
    public void sendJobanPIDSConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                       Set<Long> platformIds, String presetID, AutoSwitchData autoSwitch) {
        final AutoSwitchData a = autoSwitch == null ? AutoSwitchData.EMPTY : autoSwitch;
        PacketClient.sendJobanPIDSConfigC2S(pos1, pos2, messages, rowHidden, platformIds, presetID,
                a.autoSwitchEnabled, a.autoSwitchPreset, a.autoSwitchCountdown, a.autoSwitchDuration,
                a.depAutoSwitchEnabled, a.depAutoSwitchPreset, a.depAutoSwitchCountdown, a.depAutoSwitchDuration,
                a.depAutoSwitchUntilClose);
    }

    @Override
    public void sendRVPIDSConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                    Set<Long> platformIds, boolean hidePlatformNumber, String presetID,
                                    AutoSwitchData autoSwitch) {
        final AutoSwitchData a = autoSwitch == null ? AutoSwitchData.EMPTY : autoSwitch;
        PacketClient.sendRVPIDSConfigC2S(pos1, pos2, messages, rowHidden, platformIds, hidePlatformNumber, presetID,
                a.autoSwitchEnabled, a.autoSwitchPreset, a.autoSwitchCountdown, a.autoSwitchDuration,
                a.depAutoSwitchEnabled, a.depAutoSwitchPreset, a.depAutoSwitchCountdown, a.depAutoSwitchDuration,
                a.depAutoSwitchUntilClose);
    }
}
