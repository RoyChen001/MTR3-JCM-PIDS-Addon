package com.jspids;

import net.minecraft.resources.ResourceLocation;

public interface JspidsPackets {
    ResourceLocation PACKET_UPDATE_PIDS_PROJECTOR = new ResourceLocation(JspidsMod.MOD_ID, "packet_pids_projector_update");
    ResourceLocation PACKET_PIDS_TOOL_COPY = new ResourceLocation(JspidsMod.MOD_ID, "packet_pids_tool_copy");
    ResourceLocation PACKET_PIDS_TOOL_PASTE = new ResourceLocation(JspidsMod.MOD_ID, "packet_pids_tool_paste");
    ResourceLocation PACKET_UPDATE_PIDS_1A = new ResourceLocation(JspidsMod.MOD_ID, "packet_pids_1a_update");
    ResourceLocation PACKET_OPEN_PIDS_PROJECTOR_SCREEN = new ResourceLocation(JspidsMod.MOD_ID, "packet_open_pids_projector_screen");
    ResourceLocation PACKET_OPEN_PIDS_1A_SCREEN = new ResourceLocation(JspidsMod.MOD_ID, "packet_open_pids_1a_screen");
}
