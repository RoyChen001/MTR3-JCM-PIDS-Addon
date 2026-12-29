package com.jspids.fabric.mixin;

import com.jspids.compat.AutoSwitchData;
import com.jspids.compat.PIDS1APresetHolder;
import com.jspids.packet.JspidsPacketServer;
import fabric.com.jsblock.block.BlockPIDSBaseHorizontal;
import fabric.com.jsblock.block.PIDS1A;
import mtr.block.IBlock;
import mtr.data.IPIDS;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockPIDSBaseHorizontal.class)
public abstract class MixinBlockPIDSBaseHorizontal {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true, remap = true)
    private void jspids$onPids1AUse(BlockState state, Level world, BlockPos pos, Player player,
                                    InteractionHand hand, BlockHitResult hit,
                                    CallbackInfoReturnable<InteractionResult> cir) {
        if (!((Object) this instanceof PIDS1A)) {
            return;
        }
        final InteractionResult result = IBlock.checkHoldingBrush(world, player, () -> {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return;
            }
            final BlockPos pos2 = state.hasProperty(BlockPIDSBaseHorizontal.FACING)
                    ? pos.relative(state.getValue(BlockPIDSBaseHorizontal.FACING))
                    : pos;
            final BlockEntity entity = world.getBlockEntity(pos);
            final int maxArrivals = entity instanceof IPIDS.TileEntityPIDS pids ? pids.getMaxArrivals() : PIDS1A.TileEntityBlockPIDS1A.MAX_ARRIVALS;
            final String[] messages = new String[maxArrivals];
            final boolean[] rowHidden = new boolean[maxArrivals];
            final java.util.Set<Long> platformIds = new java.util.HashSet<>();
            if (entity instanceof IPIDS.TileEntityPIDS pids) {
                pids.syncData();
                for (int i = 0; i < maxArrivals; i++) {
                    messages[i] = pids.getMessage(i);
                    rowHidden[i] = pids.getHideArrival(i);
                }
                platformIds.addAll(pids.getPlatformIds());
            }
            String presetId = "pids_1a";
            AutoSwitchData autoSwitch = AutoSwitchData.EMPTY;
            if (entity instanceof PIDS1APresetHolder holder) {
                final String stored = holder.jspids$getPresetId();
                if (stored != null && !stored.isEmpty()) {
                    presetId = stored;
                }
                autoSwitch = holder.jspids$getAutoSwitch();
            }
            JspidsPacketServer.sendPids1AScreenS2C(serverPlayer, pos, pos2, maxArrivals, messages, rowHidden, platformIds, presetId, autoSwitch);
        });
        if (result == InteractionResult.SUCCESS) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}