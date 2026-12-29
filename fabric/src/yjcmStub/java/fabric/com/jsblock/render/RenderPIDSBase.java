package fabric.com.jsblock.render;

import fabric.com.jsblock.data.PIDSPreset;
import com.mojang.blaze3d.vertex.PoseStack;
import mtr.data.IGui;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.BlockEntityRendererMapper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.Level;
import java.util.List;

public abstract class RenderPIDSBase<T extends BlockEntityMapper> extends BlockEntityRendererMapper<T> implements IGui {
    public RenderPIDSBase(BlockEntityRenderDispatcher dispatcher, int maxArrivals) {
        super(dispatcher);
    }

    @Override
    public void render(T entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {}

    public abstract void render(T entity, Level world, String[] customMessages, boolean[] rowHidden, boolean hidePlatformNumber, PIDSPreset preset, List<Long> platformIds, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay);
}
