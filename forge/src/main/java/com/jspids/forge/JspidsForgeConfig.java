package com.jspids.forge;

import com.jspids.screen.AddonConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

public final class JspidsForgeConfig {
    private JspidsForgeConfig() {
    }

    public static void registerConfig() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new AddonConfigScreen(parent))
        );
    }
}
