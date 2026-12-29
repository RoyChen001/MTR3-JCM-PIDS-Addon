package com.jspids;

import com.jspids.block.PIDSProjectorBlock;
import mtr.RegistryObject;
import mtr.mappings.RegistryUtilities;
import net.minecraft.world.level.block.entity.BlockEntityType;

public interface JspidsBlockEntities {
    RegistryObject<BlockEntityType<PIDSProjectorBlock.PIDSProjectorBlockEntity>> PIDS_PROJECTOR_TILE_ENTITY =
            new RegistryObject<>(() -> RegistryUtilities.getBlockEntityType(
                    PIDSProjectorBlock.PIDSProjectorBlockEntity::new,
                    JspidsBlocks.PIDS_PROJECTOR.get()
            ));
}
