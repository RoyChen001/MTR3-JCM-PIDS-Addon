package com.jspids.render;

import com.jspids.block.PIDSProjectorBlock;
import mtr.mappings.BlockEntityRendererMapper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import com.mojang.blaze3d.vertex.PoseStack;

public class RenderPIDSProjector extends BlockEntityRendererMapper<PIDSProjectorBlock.PIDSProjectorBlockEntity> {

    public RenderPIDSProjector(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(PIDSProjectorBlock.PIDSProjectorBlockEntity entity, float tickDelta,
                       PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        ScriptedPIDSRenderer.renderProjector(entity, tickDelta, matrices, vertexConsumers, light, overlay);
    }
}
