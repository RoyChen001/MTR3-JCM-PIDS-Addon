package com.jspids.fabric.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fabric.com.jsblock.data.PIDSPreset;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PIDSPreset.class, remap = false)
public class MixinPIDSPreset {

    @Inject(method = "fromJson", at = @At("HEAD"), cancellable = true)
    private static void jspids$guardModernPresets(JsonElement element, CallbackInfoReturnable<PIDSPreset> cir) {
        if (element == null || !element.isJsonObject()) {
            return;
        }
        final JsonObject obj = element.getAsJsonObject();
        final boolean isModern = obj.has("scriptFiles")
                || obj.has("scriptTexts")
                || obj.has("components")
                || !obj.has("background")
                || obj.get("background").isJsonNull();
        if (isModern) {
            cir.setReturnValue(new PIDSPreset(
                    new ResourceLocation("mtr", "textures/block/white.png"),
                    false, false, false, null, null, null, null
            ));
        }
    }
}