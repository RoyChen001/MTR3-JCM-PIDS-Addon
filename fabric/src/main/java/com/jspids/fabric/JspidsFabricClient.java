package com.jspids.fabric;

import com.jspids.JspidsClient;
import com.jspids.JspidsMod;
import com.jspids.data.ExtendedPresetRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

public class JspidsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        JspidsClient.init();
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return new ResourceLocation(JspidsMod.MOD_ID, "presets");
            }

            @Override
            public void onResourceManagerReload(ResourceManager resourceManager) {
                ExtendedPresetRegistry.reload(resourceManager);
            }
        });
    }
}
