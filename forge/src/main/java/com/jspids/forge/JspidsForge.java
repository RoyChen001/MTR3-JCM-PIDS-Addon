package com.jspids.forge;

import com.jspids.JspidsClient;
import com.jspids.JspidsItemGroups;
import com.jspids.JspidsItems;
import com.jspids.JspidsMod;
import com.jspids.compat.YjcmBridge;
import com.jspids.data.ExtendedPresetRegistry;
import com.jspids.mappings.ForgeUtilities;
import com.jspids.packet.JspidsPacketClient;
import mtr.RegistryObject;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.DeferredRegisterHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod(JspidsMod.MOD_ID)
public class JspidsForge {

    private static final DeferredRegisterHolder<Item> ITEMS = new DeferredRegisterHolder<>(JspidsMod.MOD_ID, ForgeUtilities.registryGetItem());
    private static final DeferredRegisterHolder<Block> BLOCKS = new DeferredRegisterHolder<>(JspidsMod.MOD_ID, ForgeUtilities.registryGetBlock());
    private static final DeferredRegisterHolder<BlockEntityType<?>> BLOCK_ENTITY_TYPES = new DeferredRegisterHolder<>(JspidsMod.MOD_ID, ForgeUtilities.registryGetBlockEntityType());
    private static final DeferredRegisterHolder<CreativeModeTab> CREATIVE_MODE_TABS = new DeferredRegisterHolder<>(JspidsMod.MOD_ID, Registries.CREATIVE_MODE_TAB);

    private static final Map<ResourceLocation, List<Item>> TAB_ITEMS = new LinkedHashMap<>();

    static {
        YjcmBridge.set(new ForgeYjcmBridge());
        CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
                .icon(() -> new ItemStack(JspidsItems.PIDS_CONFIG_TOOL.get()))
                .title(Component.translatable("itemGroup.jspids.main"))
                .build());

        JspidsMod.init(
                JspidsForge::registerBlock,
                JspidsForge::registerTabItem,
                JspidsForge::registerBlockItem,
                JspidsForge::registerBlockEntityType
        );
    }

    public JspidsForge() {
        final IEventBus eventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeUtilities.registerModEventBus(JspidsMod.MOD_ID, eventBus);
        ITEMS.register();
        BLOCKS.register();
        BLOCK_ENTITY_TYPES.register();
        CREATIVE_MODE_TABS.register();
        eventBus.register(CreativeTabHandler.class);
        MinecraftForge.EVENT_BUS.register(PidsToolHandler.class);
        eventBus.register(ClientSetupHandler.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> eventBus.register(ForgeUtilities.ClientsideEvents.class));
    }

    private static void registerBlock(String path, RegistryObject<Block> block) {
        BLOCKS.register(path, block::get);
    }

    private static void registerTabItem(String path, RegistryObject<Item> item) {
        ITEMS.register(path, () -> {
            final Item built = item.get();
            TAB_ITEMS.computeIfAbsent(JspidsItemGroups.MAIN, k -> new ArrayList<>()).add(built);
            return built;
        });
    }

    private static void registerBlockItem(String path, RegistryObject<Block> block, ResourceLocation tab) {
        registerBlock(path, block);
        ITEMS.register(path, () -> {
            final BlockItem blockItem = new BlockItem(block.get(), new Item.Properties());
            TAB_ITEMS.computeIfAbsent(tab, k -> new ArrayList<>()).add(blockItem);
            return blockItem;
        });
    }

    private static <T extends BlockEntityMapper> void registerBlockEntityType(String path, RegistryObject<? extends BlockEntityType<? extends BlockEntityMapper>> type) {
        BLOCK_ENTITY_TYPES.register(path, type::get);
    }

    public static class PidsToolHandler {
        @SubscribeEvent
        public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
            if (!event.getEntity().getItemInHand(event.getHand()).is(JspidsItems.PIDS_CONFIG_TOOL.get())) {
                return;
            }
            if (!JspidsMod.isManagedPidsEntity(event.getLevel().getBlockEntity(event.getPos()))) {
                return;
            }
            if (event.getSide().isClient()) {
                JspidsPacketClient.sendPidsToolPaste(event.getPos());
            }
            event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
            if (!event.getEntity().getItemInHand(event.getHand()).is(JspidsItems.PIDS_CONFIG_TOOL.get())) {
                return;
            }
            if (event.getSide().isClient()) {
                JspidsPacketClient.sendPidsToolCopy(event.getPos());
            }
            event.setCanceled(true);
        }
    }

    public static class CreativeTabHandler {
        @SubscribeEvent
        public static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
            final ResourceLocation key = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(event.getTab());
            if (key == null || !key.getNamespace().equals(JspidsMod.MOD_ID)) {
                return;
            }
            final List<Item> items = TAB_ITEMS.get(key);
            if (items != null) {
                for (Item item : items) {
                    event.getEntries().put(new ItemStack(item), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                }
            }
        }
    }

    private static class ClientSetupHandler {
        @SubscribeEvent
        public static void onClientSetupEvent(FMLClientSetupEvent event) {
            JspidsClient.init();
            JspidsForgeConfig.registerConfig();
            ForgeUtilities.registerTextureStitchEvent(atlas -> {
                if (((TextureAtlas) atlas).location().getPath().equals("textures/atlas/blocks.png")) {
                    ExtendedPresetRegistry.reload(Minecraft.getInstance().getResourceManager());
                }
            });
        }
    }
}
