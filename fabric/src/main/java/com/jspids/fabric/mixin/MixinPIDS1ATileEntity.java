package com.jspids.fabric.mixin;

import com.jspids.compat.AutoSwitchData;
import com.jspids.compat.PIDS1APresetHolder;
import fabric.com.jsblock.block.BlockPIDSBaseHorizontal;
import fabric.com.jsblock.block.PIDS1A;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = PIDS1A.TileEntityBlockPIDS1A.class, remap = false)
public abstract class MixinPIDS1ATileEntity extends BlockPIDSBaseHorizontal.TileEntityBlockPIDSBaseHorizontal implements PIDS1APresetHolder {

    @Unique private static final String JSPIDS_KEY_PRESET = "screen_id";
    @Unique private static final String JSPIDS_KEY_AS_ENABLED = "auto_switch_enabled";
    @Unique private static final String JSPIDS_KEY_AS_PRESET = "auto_switch_preset";
    @Unique private static final String JSPIDS_KEY_AS_COUNTDOWN = "auto_switch_countdown";
    @Unique private static final String JSPIDS_KEY_AS_DURATION = "auto_switch_duration";
    @Unique private static final String JSPIDS_KEY_DEP_ENABLED = "dep_auto_switch_enabled";
    @Unique private static final String JSPIDS_KEY_DEP_PRESET = "dep_auto_switch_preset";
    @Unique private static final String JSPIDS_KEY_DEP_COUNTDOWN = "dep_auto_switch_countdown";
    @Unique private static final String JSPIDS_KEY_DEP_DURATION = "dep_auto_switch_duration";
    @Unique private static final String JSPIDS_KEY_DEP_UNTIL_CLOSE = "dep_auto_switch_until_close";

    @Unique private String jspids$presetId = "pids_1a";
    @Unique private AutoSwitchData jspids$autoSwitch = AutoSwitchData.EMPTY;

    protected MixinPIDS1ATileEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void readCompoundTag(CompoundTag tag) {
        super.readCompoundTag(tag);
        if (tag.contains(JSPIDS_KEY_PRESET)) {
            final String value = tag.getString(JSPIDS_KEY_PRESET);
            jspids$presetId = value.isEmpty() ? "pids_1a" : value;
        }
        jspids$autoSwitch = new AutoSwitchData(
                tag.getBoolean(JSPIDS_KEY_AS_ENABLED),
                tag.getString(JSPIDS_KEY_AS_PRESET),
                tag.getInt(JSPIDS_KEY_AS_COUNTDOWN),
                tag.getInt(JSPIDS_KEY_AS_DURATION),
                tag.getBoolean(JSPIDS_KEY_DEP_ENABLED),
                tag.getString(JSPIDS_KEY_DEP_PRESET),
                tag.getInt(JSPIDS_KEY_DEP_COUNTDOWN),
                tag.getInt(JSPIDS_KEY_DEP_DURATION),
                tag.getBoolean(JSPIDS_KEY_DEP_UNTIL_CLOSE)
        );
    }

    @Override
    public void writeCompoundTag(CompoundTag tag) {
        super.writeCompoundTag(tag);
        tag.putString(JSPIDS_KEY_PRESET, jspids$presetId == null ? "pids_1a" : jspids$presetId);
        final AutoSwitchData a = jspids$autoSwitch == null ? AutoSwitchData.EMPTY : jspids$autoSwitch;
        tag.putBoolean(JSPIDS_KEY_AS_ENABLED, a.autoSwitchEnabled);
        tag.putString(JSPIDS_KEY_AS_PRESET, a.autoSwitchPreset);
        tag.putInt(JSPIDS_KEY_AS_COUNTDOWN, a.autoSwitchCountdown);
        tag.putInt(JSPIDS_KEY_AS_DURATION, a.autoSwitchDuration);
        tag.putBoolean(JSPIDS_KEY_DEP_ENABLED, a.depAutoSwitchEnabled);
        tag.putString(JSPIDS_KEY_DEP_PRESET, a.depAutoSwitchPreset);
        tag.putInt(JSPIDS_KEY_DEP_COUNTDOWN, a.depAutoSwitchCountdown);
        tag.putInt(JSPIDS_KEY_DEP_DURATION, a.depAutoSwitchDuration);
        tag.putBoolean(JSPIDS_KEY_DEP_UNTIL_CLOSE, a.depAutoSwitchUntilClose);
    }

    @Override
    public String jspids$getPresetId() {
        return jspids$presetId == null ? "pids_1a" : jspids$presetId;
    }

    @Override
    public void jspids$setPresetId(String presetId) {
        this.jspids$presetId = presetId == null || presetId.isEmpty() ? "pids_1a" : presetId;
    }

    @Override
    public AutoSwitchData jspids$getAutoSwitch() {
        return jspids$autoSwitch == null ? AutoSwitchData.EMPTY : jspids$autoSwitch;
    }

    @Override
    public void jspids$setAutoSwitch(AutoSwitchData autoSwitch) {
        this.jspids$autoSwitch = autoSwitch == null ? AutoSwitchData.EMPTY : autoSwitch;
    }
}