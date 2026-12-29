package com.jspids.item;

import com.jspids.JspidsMod;
import com.jspids.packet.JspidsPacketClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/**
 * Right-click a PIDS to paste the copied configuration; left-click copies (handled by loader events).
 */
public class PIDSConfigToolItem extends Item {

    public PIDSConfigToolItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.jspids.pids_config_tool.desc"));
        tooltip.add(Component.translatable("item.jspids.pids_config_tool.desc2"));
        tooltip.add(Component.translatable("item.jspids.pids_config_tool.desc3"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        final Level level = context.getLevel();
        final BlockPos pos = context.getClickedPos();
        final BlockEntity entity = level.getBlockEntity(pos);
        if (!JspidsMod.isManagedPidsEntity(entity)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            JspidsPacketClient.sendPidsToolPaste(pos);
        }
        return InteractionResult.SUCCESS;
    }
}
