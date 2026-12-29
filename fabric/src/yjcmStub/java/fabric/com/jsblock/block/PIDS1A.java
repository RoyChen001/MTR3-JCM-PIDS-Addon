package fabric.com.jsblock.block;

import mtr.mappings.BlockEntityMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class PIDS1A extends BlockPIDSBaseHorizontal {
    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) { return null; }

    public static class TileEntityBlockPIDS1A extends TileEntityBlockPIDSBaseHorizontal {
        public static final int MAX_ARRIVALS = 3;
        public static final int LINES_PER_ARRIVAL = 1;

        public TileEntityBlockPIDS1A(BlockPos pos, BlockState state) {
            super(null, pos, state);
        }

        @Override
        public int getMaxArrivals() { return MAX_ARRIVALS; }
    }
}
