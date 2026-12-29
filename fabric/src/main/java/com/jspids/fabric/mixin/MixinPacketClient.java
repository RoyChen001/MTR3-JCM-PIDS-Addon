package com.jspids.fabric.mixin;

import com.jspids.config.AddonConfig;
import com.jspids.screen.JobanPIDSConfigScreen;
import com.jspids.screen.RVPIDSConfigScreen;
import fabric.com.jsblock.packet.PacketClient;
import mtr.data.IPIDS;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

@Mixin(value = PacketClient.class, remap = false)
public class MixinPacketClient {

    @Inject(method = "openJobanPIDSScreenS2C", at = @At("HEAD"), cancellable = true)
    private static void jspids$openAmberJobanPids(FriendlyByteBuf packet, CallbackInfo ci) {
        if (AddonConfig.getLegacyConfigUi()) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ci.cancel();
            return;
        }
        final BlockPos pos1 = packet.readBlockPos();
        final BlockPos pos2 = packet.readBlockPos();
        final int maxArrivals = packet.readInt();
        final String presetID = packet.readUtf();
        final boolean autoSwitchEnabled = packet.readBoolean();
        final String autoSwitchPreset = packet.readUtf();
        final int autoSwitchCountdown = packet.readInt();
        final int autoSwitchDuration = packet.readInt();
        final boolean depAutoSwitchEnabled = packet.readBoolean();
        final String depAutoSwitchPreset = packet.readUtf();
        final int depAutoSwitchCountdown = packet.readInt();
        final int depAutoSwitchDuration = packet.readInt();
        final boolean depAutoSwitchUntilClose = packet.readBoolean();

        final String[] messages = new String[maxArrivals];
        final boolean[] rowHidden = new boolean[maxArrivals];
        final Set<Long> platformIds = new HashSet<>();
        final BlockEntity be = minecraft.level.getBlockEntity(pos1);
        if (be instanceof IPIDS.TileEntityPIDS pids) {
            for (int i = 0; i < maxArrivals; i++) {
                messages[i] = pids.getMessage(i);
                rowHidden[i] = pids.getHideArrival(i);
            }
            platformIds.addAll(pids.getPlatformIds());
        }
        minecraft.execute(() -> minecraft.setScreen(new JobanPIDSConfigScreen(
                pos1, pos2, maxArrivals, messages, rowHidden, platformIds, presetID,
                autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration,
                depAutoSwitchUntilClose
        )));
        ci.cancel();
    }

    @Inject(method = "openRVPIDSScreenS2C", at = @At("HEAD"), cancellable = true)
    private static void jspids$openAmberRVPids(FriendlyByteBuf packet, CallbackInfo ci) {
        if (AddonConfig.getLegacyConfigUi()) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ci.cancel();
            return;
        }
        final BlockPos pos1 = packet.readBlockPos();
        final BlockPos pos2 = packet.readBlockPos();
        final int maxArrivals = packet.readInt();
        final boolean hidePlatformNumber = packet.readBoolean();
        final String presetID = packet.readUtf();
        final boolean autoSwitchEnabled = packet.readBoolean();
        final String autoSwitchPreset = packet.readUtf();
        final int autoSwitchCountdown = packet.readInt();
        final int autoSwitchDuration = packet.readInt();
        final boolean depAutoSwitchEnabled = packet.readBoolean();
        final String depAutoSwitchPreset = packet.readUtf();
        final int depAutoSwitchCountdown = packet.readInt();
        final int depAutoSwitchDuration = packet.readInt();
        final boolean depAutoSwitchUntilClose = packet.readBoolean();

        final String[] messages = new String[maxArrivals];
        final boolean[] rowHidden = new boolean[maxArrivals];
        final Set<Long> platformIds = new HashSet<>();
        final BlockEntity be = minecraft.level.getBlockEntity(pos1);
        if (be instanceof IPIDS.TileEntityPIDS pids) {
            for (int i = 0; i < maxArrivals; i++) {
                messages[i] = pids.getMessage(i);
                rowHidden[i] = pids.getHideArrival(i);
            }
            platformIds.addAll(pids.getPlatformIds());
        }
        minecraft.execute(() -> minecraft.setScreen(new RVPIDSConfigScreen(
                pos1, pos2, maxArrivals, messages, rowHidden, platformIds, hidePlatformNumber, presetID,
                autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration,
                depAutoSwitchUntilClose
        )));
        ci.cancel();
    }
}