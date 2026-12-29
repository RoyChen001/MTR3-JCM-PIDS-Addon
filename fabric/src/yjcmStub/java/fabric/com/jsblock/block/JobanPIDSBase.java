package fabric.com.jsblock.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;

public abstract class JobanPIDSBase extends BlockPIDSBaseHorizontal {
    public abstract static class TileEntityBlockJobanPIDS extends TileEntityBlockPIDSBaseHorizontal {
        public TileEntityBlockJobanPIDS(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override public void readCompoundTag(CompoundTag tag) {}
        @Override public void writeCompoundTag(CompoundTag tag) {}
        public abstract int getMaxArrivals();
        public void setData(String[] customMessages, boolean[] rowHidden, Set<Long> platformIds, int maxArrivals, String presetID, boolean autoSwitchEnabled, String autoSwitchPreset, int autoSwitchCountdown, int autoSwitchDuration, boolean depAutoSwitchEnabled, String depAutoSwitchPreset, int depAutoSwitchCountdown, int depAutoSwitchDuration, boolean depAutoSwitchUntilClose) {}
        public String getPresetID() { return ""; }
        public boolean getAutoSwitchEnabled() { return false; }
        public String getAutoSwitchPreset() { return ""; }
        public int getAutoSwitchCountdown() { return 0; }
        public int getAutoSwitchDuration() { return 0; }
        public boolean getDepAutoSwitchEnabled() { return false; }
        public String getDepAutoSwitchPreset() { return ""; }
        public int getDepAutoSwitchCountdown() { return 0; }
        public int getDepAutoSwitchDuration() { return 0; }
        public boolean getDepAutoSwitchUntilClose() { return false; }
    }
}
