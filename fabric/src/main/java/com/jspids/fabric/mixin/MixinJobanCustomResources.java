package com.jspids.fabric.mixin;

import com.jspids.data.ExtendedPresetRegistry;
import fabric.com.jsblock.client.JobanCustomResources;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JobanCustomResources.class, remap = false)
public class MixinJobanCustomResources {

    @Inject(method = "reload", at = @At("TAIL"))
    private static void jspids$afterYjcmReload(ResourceManager manager, CallbackInfo ci) {
        ExtendedPresetRegistry.reload(manager);
    }
}