package com.jspids.fabric;

import com.jspids.JspidsBlocks;
import com.jspids.JspidsItemGroups;
import com.jspids.JspidsItems;
import com.jspids.JspidsMod;
import com.jspids.compat.YjcmBridge;
import com.jspids.packet.JspidsPacketClient;
import mtr.RegistryObject;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.RegistryUtilities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JspidsFabric implements ModInitializer {

    private static final Map<ResourceLocation, List<Item>> TAB_ITEMS = new LinkedHashMap<>();

    @Override
    public void onInitialize() {
        YjcmBridge.set(new FabricYjcmBridge());
        JspidsMod.init(
                JspidsFabric::registerBlock,
                JspidsFabric::registerTabItem,
                JspidsFabric::registerBlockItem,
                JspidsFabric::registerBlockEntityType
        );

        final CreativeModeTab tab = FabricItemGroup.builder()
                .icon(() -> new ItemStack(JspidsItems.PIDS_CONFIG_TOOL.get()))
                .title(Component.translatable("itemGroup.jspids.main"))
                .displayItems((ctx, entries) -> {
                    final List<Item> items = TAB_ITEMS.get(JspidsItemGroups.MAIN);
                    if (items != null) {
                        items.forEach(entries::accept);
                    }
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, JspidsItemGroups.MAIN, tab);

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            final BlockPos pos = hitResult.getBlockPos();
            if (world.isClientSide()
                    && player.getItemInHand(hand).is(JspidsItems.PIDS_CONFIG_TOOL.get())
                    && JspidsMod.isManagedPidsEntity(world.getBlockEntity(pos))) {
                JspidsPacketClient.sendPidsToolPaste(pos);
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!world.isClientSide() || !player.getItemInHand(hand).is(JspidsItems.PIDS_CONFIG_TOOL.get())) {
                return InteractionResult.PASS;
            }
            JspidsPacketClient.sendPidsToolCopy(pos);
            return InteractionResult.FAIL;
        });
    }

    private static void registerBlock(String path, RegistryObject<Block> block) {
        Registry.register(RegistryUtilities.registryGetBlock(), new ResourceLocation(JspidsMod.MOD_ID, path), block.get());
    }

    private static void registerTabItem(String path, RegistryObject<Item> item) {
        Registry.register(RegistryUtilities.registryGetItem(), new ResourceLocation(JspidsMod.MOD_ID, path), item.get());
        TAB_ITEMS.computeIfAbsent(JspidsItemGroups.MAIN, k -> new ArrayList<>()).add(item.get());
    }

    private static void registerBlockItem(String path, RegistryObject<Block> block, ResourceLocation tab) {
        registerBlock(path, block);
        final BlockItem blockItem = new BlockItem(block.get(), new Item.Properties());
        Registry.register(RegistryUtilities.registryGetItem(), new ResourceLocation(JspidsMod.MOD_ID, path), blockItem);
        TAB_ITEMS.computeIfAbsent(tab, k -> new ArrayList<>()).add(blockItem);
    }

    private static <T extends BlockEntityMapper> void registerBlockEntityType(String path, RegistryObject<? extends BlockEntityType<? extends BlockEntityMapper>> type) {
        Registry.register(RegistryUtilities.registryGetBlockEntityType(), new ResourceLocation(JspidsMod.MOD_ID, path), type.get());
    }
}
