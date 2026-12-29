package com.jspids.mixin;

import com.jspids.compat.PIDS1APresetHolder;
import com.jspids.render.ScriptedPIDSRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import mtr.mappings.BlockEntityMapper;
import mtr.render.RenderPIDS;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderPIDS.class, remap = false)
public abstract class MixinMTRRenderPIDS {

    @Inject(
        method = "render(Lmtr/mappings/BlockEntityMapper;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void jspids$renderPids1A(BlockEntityMapper entity, float tickDelta, PoseStack matrices,
                                     MultiBufferSource vertexConsumers, int light, int overlay, CallbackInfo ci) {
        if (entity instanceof PIDS1APresetHolder holder) {
            if (ScriptedPIDSRenderer.tryRenderPids1A(entity, holder, tickDelta, matrices, vertexConsumers, light, overlay)) {
                ci.cancel();
            }
        }
    }
}
