package com.jspids;

import com.jspids.compat.YjcmBridge;
import com.jspids.packet.JspidsPacketServer;
import mtr.Registry;
import mtr.RegistryObject;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.BiConsumer;

public class JspidsMod {
    public static final String MOD_ID = "jspids";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @FunctionalInterface
    public interface RegisterBlockItem {
        void accept(String path, RegistryObject<Block> block, ResourceLocation creativeTab);
    }

    public static void init(
            BiConsumer<String, RegistryObject<Block>> registerBlock,
            BiConsumer<String, RegistryObject<Item>> registerTabItem,
            RegisterBlockItem registerBlockItem,
            BiConsumer<String, RegistryObject<? extends BlockEntityType<? extends BlockEntityMapper>>> registerBlockEntityType) {
        registerBlockItem.accept("pids_projector", JspidsBlocks.PIDS_PROJECTOR, JspidsItemGroups.MAIN);
        registerTabItem.accept("pids_config_tool", JspidsItems.PIDS_CONFIG_TOOL);
        registerBlockEntityType.accept("pids_projector_tile_entity", JspidsBlockEntities.PIDS_PROJECTOR_TILE_ENTITY);

        Registry.registerNetworkReceiver(JspidsPackets.PACKET_UPDATE_PIDS_PROJECTOR, JspidsPacketServer::receivePidsProjectorC2S);
        Registry.registerNetworkReceiver(JspidsPackets.PACKET_PIDS_TOOL_COPY, JspidsPacketServer::receivePidsToolCopy);
        Registry.registerNetworkReceiver(JspidsPackets.PACKET_PIDS_TOOL_PASTE, JspidsPacketServer::receivePidsToolPaste);
        Registry.registerNetworkReceiver(JspidsPackets.PACKET_UPDATE_PIDS_1A, JspidsPacketServer::receivePids1AConfigC2S);
    }

    public static String getVersion() {
        return "1.0.0";
    }

    public static String getMTRVersion() {
        try {
            return mtr.MTR.class.getPackage().getImplementationVersion() != null
                    ? mtr.MTR.class.getPackage().getImplementationVersion()
                    : "3.6.3";
        } catch (Throwable ignored) {
            return "3.6.3";
        }
    }

    public static boolean isManagedPidsEntity(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return entity instanceof com.jspids.block.PIDSProjectorBlock.PIDSProjectorBlockEntity
                || YjcmBridge.get().isJobanPidsTileEntity(entity)
                || YjcmBridge.get().isPids1ATileEntity(entity);
    }
}
