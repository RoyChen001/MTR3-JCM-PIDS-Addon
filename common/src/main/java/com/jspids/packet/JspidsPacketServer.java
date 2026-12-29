package com.jspids.packet;

import com.jspids.JspidsMod;
import com.jspids.JspidsPackets;
import com.jspids.block.PIDSProjectorBlock;
import com.jspids.compat.AutoSwitchData;
import com.jspids.compat.PIDS1APresetHolder;
import com.jspids.compat.YjcmBridge;
import io.netty.buffer.Unpooled;
import mtr.Registry;
import mtr.data.IPIDS;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static mtr.data.SerializedDataBase.PACKET_STRING_READ_LENGTH;

public class JspidsPacketServer {

    private static final Map<UUID, CompoundTag> PIDS_TOOL_CLIPBOARD = new HashMap<>();

    public static void receivePidsToolCopy(MinecraftServer server, ServerPlayer player, FriendlyByteBuf packet) {
        final BlockPos pos = packet.readBlockPos();
        server.execute(() -> {
            final BlockEntity entity = player.level().getBlockEntity(pos);
            if (JspidsMod.isManagedPidsEntity(entity)) {
                PIDS_TOOL_CLIPBOARD.put(player.getUUID(), entity.saveWithoutMetadata());
                player.displayClientMessage(Component.translatable("message.jspids.pids_tool.copied"), true);
            }
        });
    }

    public static void receivePidsToolPaste(MinecraftServer server, ServerPlayer player, FriendlyByteBuf packet) {
        final BlockPos pos = packet.readBlockPos();
        server.execute(() -> {
            final CompoundTag copied = PIDS_TOOL_CLIPBOARD.get(player.getUUID());
            if (copied == null) {
                player.displayClientMessage(Component.translatable("message.jspids.pids_tool.empty"), true);
                return;
            }
            final BlockEntity entity = player.level().getBlockEntity(pos);
            if (!JspidsMod.isManagedPidsEntity(entity)) {
                return;
            }

            final CompoundTag tag = copied.copy();
            tag.remove("id");
            tag.remove("x");
            tag.remove("y");
            tag.remove("z");

            final BlockState state = player.level().getBlockState(pos);
            final BlockPos otherPos = entity instanceof PIDSProjectorBlock.PIDSProjectorBlockEntity
                    ? pos
                    : YjcmBridge.get().getCompanionPos(state, pos);

            final BlockPos[] targets = otherPos.equals(pos) ? new BlockPos[]{pos} : new BlockPos[]{pos, otherPos};
            for (BlockPos targetPos : targets) {
                final BlockEntity target = player.level().getBlockEntity(targetPos);
                if (JspidsMod.isManagedPidsEntity(target)) {
                    target.load(tag.copy());
                    target.setChanged();
                    player.level().sendBlockUpdated(targetPos, target.getBlockState(), target.getBlockState(), 3);
                }
            }
            player.displayClientMessage(Component.translatable("message.jspids.pids_tool.pasted"), true);
        });
    }

    public static void sendPidsProjectorScreenS2C(ServerPlayer player, BlockPos pos, String presetID,
                                                  String[] messages, boolean[] rowHidden, boolean hidePlatformNumber,
                                                  Set<Long> platformIds,
                                                  double offsetX, double offsetY, double offsetZ,
                                                  double rotateX, double rotateY, double rotateZ, double scale,
                                                  AutoSwitchData autoSwitch) {
        final FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        packet.writeBlockPos(pos);
        packet.writeInt(messages.length);
        for (String message : messages) {
            packet.writeUtf(message == null ? "" : message);
        }
        packet.writeInt(rowHidden.length);
        for (boolean hidden : rowHidden) {
            packet.writeBoolean(hidden);
        }
        packet.writeInt(platformIds.size());
        platformIds.forEach(packet::writeLong);
        packet.writeBoolean(hidePlatformNumber);
        packet.writeUtf(presetID == null ? "" : presetID);
        packet.writeDouble(offsetX);
        packet.writeDouble(offsetY);
        packet.writeDouble(offsetZ);
        packet.writeDouble(rotateX);
        packet.writeDouble(rotateY);
        packet.writeDouble(rotateZ);
        packet.writeDouble(scale);
        writeAutoSwitch(packet, autoSwitch);
        Registry.sendToPlayer(player, JspidsPackets.PACKET_OPEN_PIDS_PROJECTOR_SCREEN, packet);
    }

    public static void sendPids1AScreenS2C(ServerPlayer player, BlockPos pos1, BlockPos pos2, int maxArrivals,
                                           String[] messages, boolean[] rowHidden, Set<Long> platformIds,
                                           String presetID, AutoSwitchData autoSwitch) {
        final FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        packet.writeBlockPos(pos1);
        packet.writeBlockPos(pos2);
        packet.writeInt(maxArrivals);
        packet.writeInt(messages.length);
        for (String message : messages) {
            packet.writeUtf(message == null ? "" : message);
        }
        packet.writeInt(rowHidden.length);
        for (boolean hidden : rowHidden) {
            packet.writeBoolean(hidden);
        }
        packet.writeInt(platformIds.size());
        platformIds.forEach(packet::writeLong);
        packet.writeUtf(presetID == null ? "" : presetID);
        writeAutoSwitch(packet, autoSwitch);
        Registry.sendToPlayer(player, JspidsPackets.PACKET_OPEN_PIDS_1A_SCREEN, packet);
    }

    public static void receivePidsProjectorC2S(MinecraftServer server, ServerPlayer player, FriendlyByteBuf packet) {
        final BlockPos pos = packet.readBlockPos();
        final int messageCount = packet.readInt();
        final String[] messages = new String[messageCount];
        for (int i = 0; i < messageCount; i++) {
            messages[i] = packet.readUtf(PACKET_STRING_READ_LENGTH);
        }
        final int rowCount = packet.readInt();
        final boolean[] rowHidden = new boolean[rowCount];
        for (int i = 0; i < rowCount; i++) {
            rowHidden[i] = packet.readBoolean();
        }
        final int platformCount = packet.readInt();
        final Set<Long> platformIds = new HashSet<>();
        for (int i = 0; i < platformCount; i++) {
            platformIds.add(packet.readLong());
        }
        final boolean hidePlatformNumber = packet.readBoolean();
        final String presetID = packet.readUtf(PACKET_STRING_READ_LENGTH);
        final double offsetX = packet.readDouble();
        final double offsetY = packet.readDouble();
        final double offsetZ = packet.readDouble();
        final double rotateX = packet.readDouble();
        final double rotateY = packet.readDouble();
        final double rotateZ = packet.readDouble();
        final double scale = packet.readDouble();
        final AutoSwitchData autoSwitch = readAutoSwitch(packet);
        server.execute(() -> {
            final BlockEntity entity = player.level().getBlockEntity(pos);
            if (entity instanceof PIDSProjectorBlock.PIDSProjectorBlockEntity projector) {
                projector.setPresetID(presetID);
                projector.setHidePlatformNumber(hidePlatformNumber);
                projector.setData(messages, rowHidden, platformIds, 0);
                projector.setProjectorTransform(offsetX, offsetY, offsetZ, rotateX, rotateY, rotateZ, scale);
                projector.setAutoSwitch(autoSwitch);
            } else {
                JspidsMod.LOGGER.warn("[PIDS projector] server could not apply at {}: {}", pos, entity);
            }
        });
    }

    public static void receivePids1AConfigC2S(MinecraftServer server, ServerPlayer player, FriendlyByteBuf packet) {
        final BlockPos pos1 = packet.readBlockPos();
        final BlockPos pos2 = packet.readBlockPos();
        final int maxArrivals = packet.readInt();
        final String[] messages = new String[maxArrivals];
        final boolean[] rowHidden = new boolean[maxArrivals];
        for (int i = 0; i < maxArrivals; i++) {
            messages[i] = packet.readUtf(PACKET_STRING_READ_LENGTH);
            rowHidden[i] = packet.readBoolean();
        }
        final int platformCount = packet.readInt();
        final Set<Long> platformIds = new HashSet<>();
        for (int i = 0; i < platformCount; i++) {
            platformIds.add(packet.readLong());
        }
        final String presetID = packet.readUtf(PACKET_STRING_READ_LENGTH);
        final AutoSwitchData autoSwitch = readAutoSwitch(packet);
        server.execute(() -> {
            for (BlockPos targetPos : new BlockPos[]{pos1, pos2}) {
                final BlockEntity entity = player.level().getBlockEntity(targetPos);
                if (entity instanceof IPIDS.TileEntityPIDS pids) {
                    pids.setData(messages, rowHidden, platformIds, 1);
                }
                if (entity instanceof PIDS1APresetHolder holder) {
                    holder.jspids$setPresetId(presetID);
                    holder.jspids$setAutoSwitch(autoSwitch);
                    entity.setChanged();
                    player.level().sendBlockUpdated(targetPos, entity.getBlockState(), entity.getBlockState(), 3);
                }
            }
        });
    }

    private static void writeAutoSwitch(FriendlyByteBuf packet, AutoSwitchData autoSwitch) {
        final AutoSwitchData data = autoSwitch == null ? AutoSwitchData.EMPTY : autoSwitch;
        packet.writeBoolean(data.autoSwitchEnabled);
        packet.writeUtf(data.autoSwitchPreset);
        packet.writeInt(data.autoSwitchCountdown);
        packet.writeInt(data.autoSwitchDuration);
        packet.writeBoolean(data.depAutoSwitchEnabled);
        packet.writeUtf(data.depAutoSwitchPreset);
        packet.writeInt(data.depAutoSwitchCountdown);
        packet.writeInt(data.depAutoSwitchDuration);
        packet.writeBoolean(data.depAutoSwitchUntilClose);
    }

    private static AutoSwitchData readAutoSwitch(FriendlyByteBuf packet) {
        return new AutoSwitchData(
                packet.readBoolean(),
                packet.readUtf(PACKET_STRING_READ_LENGTH),
                packet.readInt(),
                packet.readInt(),
                packet.readBoolean(),
                packet.readUtf(PACKET_STRING_READ_LENGTH),
                packet.readInt(),
                packet.readInt(),
                packet.readBoolean()
        );
    }
}
