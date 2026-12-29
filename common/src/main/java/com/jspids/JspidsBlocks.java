package com.jspids;

import com.jspids.block.PIDSProjectorBlock;
import mtr.RegistryObject;
import net.minecraft.world.level.block.Block;

public interface JspidsBlocks {
    RegistryObject<Block> PIDS_PROJECTOR = new RegistryObject<>(PIDSProjectorBlock::new);
}
