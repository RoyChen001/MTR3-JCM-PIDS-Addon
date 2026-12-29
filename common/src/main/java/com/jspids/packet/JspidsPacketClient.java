package com.jspids.packet;

import com.jspids.JspidsPackets;
import com.jspids.compat.AutoSwitchData;
import com.jspids.screen.PIDS1AConfigScreen;
import com.jspids.screen.PIDSProjectorScreen;
import io.netty.buffer.Unpooled;
import mtr.RegistryClient;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.HashSet;
import java.util.Set;

import static mtr.data.SerializedDataBase.PACKET_STRING_READ_LENGTH;

public class JspidsPacketClient {

    public static void sendPidsToolCopy(BlockPos pos) {
        final FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        packet.writeBlockPos(pos);
        RegistryClient.sendToServer(JspidsPackets.PACKET_PIDS_TOOL_COPY, packet);
    }

    public static void sendPidsToolPaste(BlockPos pos) {
        final FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        packet.writeBlockPos(pos);
        RegistryClient.sendToServer(JspidsPackets.PACKET_PIDS_TOOL_PASTE, packet);
    }

    public static void sendPidsProjectorC2S(BlockPos pos, String presetID,
                                            String[] messages, boolean[] rowHidden,
                                            boolean hidePlatformNumber, Set<Long> platformIds,
                                            double offsetX, double offsetY, double offsetZ,
                                            double rotateX, double rotateY, double rotateZ, double scale,
                                            boolean autoSwitchEnabled, String autoSwitchPreset,
                                            int autoSwitchCountdown, int autoSwitchDuration,
                                            boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                                            int depAutoSwitchCountdown, int depAutoSwitchDuration,
                                            boolean depAutoSwitchUntilClose) {
        final FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        packet.writeBlockPos(pos);
        final int msgLen = messages == null ? 0 : messages.length;
        packet.writeInt(msgLen);
        for (int i = 0; i < msgLen; i++) {
            packet.writeUtf(messages[i] == null ? "" : messages[i]);
        }
        final int rowLen = rowHidden == null ? 0 : rowHidden.length;
        packet.writeInt(rowLen);
        for (int i = 0; i < rowLen; i++) {
            packet.writeBoolean(rowHidden[i]);
        }
        packet.writeInt(platformIds == null ? 0 : platformIds.size());
        if (platformIds != null) {
            platformIds.forEach(packet::writeLong);
        }
        packet.writeBoolean(hidePlatformNumber);
        packet.writeUtf(presetID == null ? "" : presetID);
        packet.writeDouble(offsetX);
        packet.writeDouble(offsetY);
        packet.writeDouble(offsetZ);
        packet.writeDouble(rotateX);
        packet.writeDouble(rotateY);
        packet.writeDouble(rotateZ);
        packet.writeDouble(scale);
        writeAutoSwitch(packet, autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration, depAutoSwitchUntilClose);
        RegistryClient.sendToServer(JspidsPackets.PACKET_UPDATE_PIDS_PROJECTOR, packet);
    }

    public static void sendPids1AConfigC2S(BlockPos pos1, BlockPos pos2, String[] messages, boolean[] rowHidden,
                                           Set<Long> platformIds, String presetID,
                                           boolean autoSwitchEnabled, String autoSwitchPreset,
                                           int autoSwitchCountdown, int autoSwitchDuration,
                                           boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                                           int depAutoSwitchCountdown, int depAutoSwitchDuration,
                                           boolean depAutoSwitchUntilClose) {
        final FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        packet.writeBlockPos(pos1);
        packet.writeBlockPos(pos2);
        packet.writeInt(messages.length);
        for (int i = 0; i < messages.length; i++) {
            packet.writeUtf(messages[i] == null ? "" : messages[i]);
            packet.writeBoolean(i < rowHidden.length && rowHidden[i]);
        }
        packet.writeInt(platformIds.size());
        platformIds.forEach(packet::writeLong);
        packet.writeUtf(presetID == null ? "" : presetID);
        writeAutoSwitch(packet, autoSwitchEnabled, autoSwitchPreset, autoSwitchCountdown, autoSwitchDuration,
                depAutoSwitchEnabled, depAutoSwitchPreset, depAutoSwitchCountdown, depAutoSwitchDuration, depAutoSwitchUntilClose);
        RegistryClient.sendToServer(JspidsPackets.PACKET_UPDATE_PIDS_1A, packet);
    }

    public static void openPidsProjectorScreenS2C(FriendlyByteBuf packet) {
        final BlockPos pos = packet.readBlockPos();
        final int msgLen = packet.readInt();
        final String[] messages = new String[msgLen];
        for (int i = 0; i < msgLen; i++) {
            messages[i] = packet.readUtf(PACKET_STRING_READ_LENGTH);
        }
        final int rowLen = packet.readInt();
        final boolean[] rowHidden = new boolean[rowLen];
        for (int i = 0; i < rowLen; i++) {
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
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.setScreen(new PIDSProjectorScreen(
                pos, presetID, messages, rowHidden, hidePlatformNumber, platformIds,
                offsetX, offsetY, offsetZ, rotateX, rotateY, rotateZ, scale,
                autoSwitch.autoSwitchEnabled, autoSwitch.autoSwitchPreset, autoSwitch.autoSwitchCountdown, autoSwitch.autoSwitchDuration,
                autoSwitch.depAutoSwitchEnabled, autoSwitch.depAutoSwitchPreset, autoSwitch.depAutoSwitchCountdown, autoSwitch.depAutoSwitchDuration, autoSwitch.depAutoSwitchUntilClose
        )));
    }

    public static void openPids1AScreenS2C(FriendlyByteBuf packet) {
        final BlockPos pos1 = packet.readBlockPos();
        final BlockPos pos2 = packet.readBlockPos();
        final int maxArrivals = packet.readInt();
        final int msgLen = packet.readInt();
        final String[] messages = new String[Math.max(maxArrivals, msgLen)];
        for (int i = 0; i < msgLen; i++) {
            messages[i] = packet.readUtf(PACKET_STRING_READ_LENGTH);
        }
        final int rowLen = packet.readInt();
        final boolean[] rowHidden = new boolean[Math.max(maxArrivals, rowLen)];
        for (int i = 0; i < rowLen; i++) {
            rowHidden[i] = packet.readBoolean();
        }
        final int platformCount = packet.readInt();
        final Set<Long> platformIds = new HashSet<>();
        for (int i = 0; i < platformCount; i++) {
            platformIds.add(packet.readLong());
        }
        final String presetID = packet.readUtf(PACKET_STRING_READ_LENGTH);
        final AutoSwitchData autoSwitch = readAutoSwitch(packet);
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.setScreen(new PIDS1AConfigScreen(
                pos1, pos2, maxArrivals, messages, rowHidden, platformIds, presetID,
                autoSwitch.autoSwitchEnabled, autoSwitch.autoSwitchPreset, autoSwitch.autoSwitchCountdown, autoSwitch.autoSwitchDuration,
                autoSwitch.depAutoSwitchEnabled, autoSwitch.depAutoSwitchPreset, autoSwitch.depAutoSwitchCountdown, autoSwitch.depAutoSwitchDuration, autoSwitch.depAutoSwitchUntilClose
        )));
    }

    private static void writeAutoSwitch(FriendlyByteBuf packet, boolean autoSwitchEnabled, String autoSwitchPreset,
                                        int autoSwitchCountdown, int autoSwitchDuration,
                                        boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                                        int depAutoSwitchCountdown, int depAutoSwitchDuration,
                                        boolean depAutoSwitchUntilClose) {
        packet.writeBoolean(autoSwitchEnabled);
        packet.writeUtf(autoSwitchPreset == null ? "" : autoSwitchPreset);
        packet.writeInt(autoSwitchCountdown);
        packet.writeInt(autoSwitchDuration);
        packet.writeBoolean(depAutoSwitchEnabled);
        packet.writeUtf(depAutoSwitchPreset == null ? "" : depAutoSwitchPreset);
        packet.writeInt(depAutoSwitchCountdown);
        packet.writeInt(depAutoSwitchDuration);
        packet.writeBoolean(depAutoSwitchUntilClose);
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
