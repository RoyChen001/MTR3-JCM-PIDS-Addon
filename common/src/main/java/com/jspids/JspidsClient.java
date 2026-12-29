package com.jspids;

import com.jspids.config.AddonConfig;
import com.jspids.packet.JspidsPacketClient;
import com.jspids.render.RenderPIDSProjector;
import com.jspids.script.ScriptDebugOverlay;
import mtr.RegistryClient;
import mtr.mappings.RegistryUtilitiesClient;

public class JspidsClient {
    public static void init() {
        AddonConfig.loadConfig();

        RegistryUtilitiesClient.registerTileEntityRenderer(
                JspidsBlockEntities.PIDS_PROJECTOR_TILE_ENTITY.get(),
                RenderPIDSProjector::new
        );

        RegistryClient.registerNetworkReceiver(
                JspidsPackets.PACKET_OPEN_PIDS_PROJECTOR_SCREEN,
                JspidsPacketClient::openPidsProjectorScreenS2C
        );
        RegistryClient.registerNetworkReceiver(
                JspidsPackets.PACKET_OPEN_PIDS_1A_SCREEN,
                JspidsPacketClient::openPids1AScreenS2C
        );

        com.jspids.script.ScriptEngine.shutter().setEnabled(!AddonConfig.getScriptRestrictionsDisabled());
        dev.architectury.event.events.client.ClientGuiEvent.RENDER_HUD.register((guiGraphics, tickDelta) ->
                ScriptDebugOverlay.render(guiGraphics));
        dev.architectury.event.events.client.ClientTickEvent.CLIENT_POST.register(client -> {
            com.jspids.script.ScriptEngine.shutter().setEnabled(!AddonConfig.getScriptRestrictionsDisabled());
            com.jspids.script.ScriptEngine.ERROR_NOTIFIER.flush();
            com.jspids.script.ScriptInstances.beginFrame(client.level);
        });
    }
}
