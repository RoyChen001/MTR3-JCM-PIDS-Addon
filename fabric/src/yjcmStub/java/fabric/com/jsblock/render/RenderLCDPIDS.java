package fabric.com.jsblock.render;

import fabric.com.jsblock.data.PIDSPreset;
import com.mojang.blaze3d.vertex.PoseStack;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.Level;
import java.util.List;

public class RenderLCDPIDS<T extends BlockEntityMapper> extends RenderPIDSBase<T> {
    private final float scale = 1.0F;
    private final int maxArrivals = 4;
    private final float startX = 0.0F;
    private final float startY = 0.0F;
    private final float startZ = 0.0F;
    private final boolean rotate90 = false;
    private final boolean showPlatforms = true;
    private final float screenWidth = 1.0F;
    private final float rotation = 0.0F;
    private final int defaultTextColor = 0;

    public RenderLCDPIDS(BlockEntityRenderDispatcher dispatcher, int maxArrivals, float startX, float startY, float startZ, float maxHeight, int maxWidth, boolean rotate90, boolean showPlatforms, boolean showArrivalNumber, int textColor, float rotation) {
        super(dispatcher, maxArrivals);
    }

    @Override
    public void render(T entity, Level world, String[] customMessages, boolean[] rowHidden, boolean hidePlatformNumber, PIDSPreset preset, List<Long> platformIds, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {}
}
