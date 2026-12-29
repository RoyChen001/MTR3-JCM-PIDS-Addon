package com.jspids.fabric.mixin;

import com.jspids.compat.AutoSwitchData;
import com.jspids.compat.PIDSGeometryProvider;
import com.jspids.render.ScriptedPIDSRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import fabric.com.jsblock.block.JobanPIDSBase;
import fabric.com.jsblock.block.PIDSRVBase;
import fabric.com.jsblock.render.RenderPIDSBase;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderPIDSBase.class, remap = false)
public abstract class MixinRenderPIDSBase {

    @Inject(
        method = "render(Lmtr/mappings/BlockEntityMapper;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void jspids$renderExtended(BlockEntityMapper entity, float tickDelta, PoseStack matrices,
                                       MultiBufferSource vertexConsumers, int light, int overlay, CallbackInfo ci) {
        if (!(this instanceof PIDSGeometryProvider geom)) {
            return;
        }
        if (!(entity instanceof JobanPIDSBase.TileEntityBlockJobanPIDS joban)) {
            return;
        }
        final boolean hidePlatform = entity instanceof PIDSRVBase.TileEntityBlockRVPIDS rv && rv.getHidePlatformNumber();
        final AutoSwitchData autoSwitch = new AutoSwitchData(
                joban.getAutoSwitchEnabled(), joban.getAutoSwitchPreset(),
                joban.getAutoSwitchCountdown(), joban.getAutoSwitchDuration(),
                joban.getDepAutoSwitchEnabled(), joban.getDepAutoSwitchPreset(),
                joban.getDepAutoSwitchCountdown(), joban.getDepAutoSwitchDuration(),
                joban.getDepAutoSwitchUntilClose()
        );
        if (ScriptedPIDSRenderer.tryRenderExtended(entity, geom, joban.getPresetID(), hidePlatform, autoSwitch,
                tickDelta, matrices, vertexConsumers, light, overlay)) {
            ci.cancel();
        }
    }
}