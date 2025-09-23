/*
 * This file is part of ViaBedrock - https://github.com/RaphiMC/ViaBedrock
 * Copyright (C) 2023-2025 RK_01/RaphiMC and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.raphimc.viabedrock.protocol.packet;

import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import com.viaversion.viaversion.api.protocol.remapper.PacketHandler;
import com.viaversion.viaversion.api.type.Types;
import com.viaversion.viaversion.protocols.v1_21_5to1_21_6.packet.ServerboundPackets1_21_6;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.raphimc.viabedrock.ViaBedrock;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.storage.ServuxProtocolStorage;

import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

public class ServuxPackets {

    public static final String SERVUX_CHANNEL = "servux:main";

    // Servux V3 Sub-protocol identifiers
    public static final byte PACKET_HELLO = 0x01;
    public static final byte PACKET_ENTITY_DATA_REQUEST = 0x02;
    public static final byte PACKET_ENTITY_DATA_RESPONSE = 0x03;
    public static final byte PACKET_SCHEMATIC_UPLOAD = 0x04;
    public static final byte PACKET_SCHEMATIC_DOWNLOAD = 0x05;
    public static final byte PACKET_ACCURATE_PLACEMENT = 0x06;
    public static final byte PACKET_PERMISSION_CHECK = 0x07;

    public static final PacketHandler SERVUX_PACKET_HANDLER = wrapper -> {
        final String channel = wrapper.read(Types.STRING);
        if (!SERVUX_CHANNEL.equals(channel)) {
            return; // Not a Servux packet
        }

        wrapper.cancel(); // Cancel forwarding to prevent client confusion

        final byte[] data = wrapper.read(Types.SERVERBOUND_CUSTOM_PAYLOAD_DATA);
        final ByteBuf buffer = Unpooled.wrappedBuffer(data);

        try {
            final byte packetType = buffer.readByte();
            final ServuxProtocolStorage storage = wrapper.user().get(ServuxProtocolStorage.class);

            if (storage == null) {
                wrapper.user().put(new ServuxProtocolStorage());
            }

            switch (packetType) {
                case PACKET_HELLO -> handleServuxHello(wrapper.user(), buffer);
                case PACKET_ENTITY_DATA_RESPONSE -> handleEntityDataResponse(wrapper.user(), buffer);
                case PACKET_SCHEMATIC_DOWNLOAD -> handleSchematicDownload(wrapper.user(), buffer);
                case PACKET_PERMISSION_CHECK -> handlePermissionCheck(wrapper.user(), buffer);
                default -> ViaBedrock.getPlatform().getLogger().log(Level.WARNING,
                    "Unknown Servux packet type: " + packetType);
            }
        } catch (Exception e) {
            ViaBedrock.getPlatform().getLogger().log(Level.WARNING,
                "Error handling Servux packet", e);
        } finally {
            buffer.release();
        }
    };

    private static void handleServuxHello(UserConnection user, ByteBuf data) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        final int protocolVersion = data.readUnsignedByte();
        final int supportedFeatures = data.readInt();

        storage.setServuxDetected(true);
        storage.setProtocolVersion(protocolVersion);
        storage.setSupportedFeatures(supportedFeatures);

        ViaBedrock.getPlatform().getLogger().log(Level.INFO,
            "Servux V" + protocolVersion + " detected with features: " + supportedFeatures);
    }

    private static void handleEntityDataResponse(UserConnection user, ByteBuf data) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        final int transactionId = data.readInt();
        final int entityCount = data.readUnsignedShort();

        // Process entity data for blueprint operations
        for (int i = 0; i < entityCount; i++) {
            final long entityId = data.readLong();
            final int nbtLength = data.readInt();
            final byte[] nbtData = new byte[nbtLength];
            data.readBytes(nbtData);

            storage.cacheEntityData(entityId, nbtData);
        }

        storage.completeTransaction(transactionId);
    }

    private static void handleSchematicDownload(UserConnection user, ByteBuf data) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        final int transactionId = data.readInt();
        final String schematicName = readString(data);
        final int dataLength = data.readInt();
        final byte[] schematicData = new byte[dataLength];
        data.readBytes(schematicData);

        storage.cacheSchematic(schematicName, schematicData);
        storage.completeTransaction(transactionId);

        ViaBedrock.getPlatform().getLogger().log(Level.INFO,
            "Downloaded schematic: " + schematicName + " (" + dataLength + " bytes)");
    }

    private static void handlePermissionCheck(UserConnection user, ByteBuf data) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        final int permissionFlags = data.readInt();

        storage.setPermissions(permissionFlags);
    }

    // Client-to-server packet sending methods
    public static void sendEntityDataRequest(UserConnection user, long[] entityIds) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        if (!storage.isServuxDetected()) return;

        final ByteBuf data = Unpooled.buffer();
        try {
            data.writeByte(PACKET_ENTITY_DATA_REQUEST);
            final int transactionId = storage.getNextTransactionId();
            data.writeInt(transactionId);
            data.writeShort(entityIds.length);

            for (long entityId : entityIds) {
                data.writeLong(entityId);
            }

            sendServuxPacket(user, data);
            storage.startTransaction(transactionId);
        } finally {
            data.release();
        }
    }

    public static void sendSchematicUpload(UserConnection user, String name, byte[] schematicData) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        if (!storage.canUploadSchematics()) return;

        final ByteBuf data = Unpooled.buffer();
        try {
            data.writeByte(PACKET_SCHEMATIC_UPLOAD);
            final int transactionId = storage.getNextTransactionId();
            data.writeInt(transactionId);
            writeString(data, name);
            data.writeInt(schematicData.length);
            data.writeBytes(schematicData);

            sendServuxPacket(user, data);
            storage.startTransaction(transactionId);
        } finally {
            data.release();
        }
    }

    public static void sendAccuratePlacement(UserConnection user, int x, int y, int z,
                                           String blockState, float hitX, float hitY, float hitZ) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        if (!storage.canUseAccuratePlacement()) return;

        final ByteBuf data = Unpooled.buffer();
        try {
            data.writeByte(PACKET_ACCURATE_PLACEMENT);
            data.writeInt(x);
            data.writeInt(y);
            data.writeInt(z);
            writeString(data, blockState);
            data.writeFloat(hitX);
            data.writeFloat(hitY);
            data.writeFloat(hitZ);

            sendServuxPacket(user, data);
        } finally {
            data.release();
        }
    }

    public static void requestSchematicDownload(UserConnection user, String schematicName) {
        final ServuxProtocolStorage storage = user.get(ServuxProtocolStorage.class);
        if (!storage.canDownloadSchematics()) return;

        final ByteBuf data = Unpooled.buffer();
        try {
            data.writeByte(PACKET_SCHEMATIC_DOWNLOAD);
            final int transactionId = storage.getNextTransactionId();
            data.writeInt(transactionId);
            writeString(data, schematicName);

            sendServuxPacket(user, data);
            storage.startTransaction(transactionId);
        } finally {
            data.release();
        }
    }

    private static void sendServuxPacket(UserConnection user, ByteBuf data) {
        try {
            final PacketWrapper packet = PacketWrapper.create(ServerboundPackets1_21_6.CUSTOM_PAYLOAD, user);
            packet.write(Types.STRING, SERVUX_CHANNEL);

            final byte[] packetData = new byte[data.readableBytes()];
            data.getBytes(data.readerIndex(), packetData);
            packet.write(Types.SERVERBOUND_CUSTOM_PAYLOAD_DATA, packetData);

            packet.sendToServer(BedrockProtocol.class);
        } catch (Exception e) {
            ViaBedrock.getPlatform().getLogger().log(Level.WARNING,
                "Failed to send Servux packet", e);
        }
    }

    private static String readString(ByteBuf buffer) {
        final int length = buffer.readUnsignedShort();
        final byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void writeString(ByteBuf buffer, String string) {
        final byte[] bytes = string.getBytes(StandardCharsets.UTF_8);
        buffer.writeShort(bytes.length);
        buffer.writeBytes(bytes);
    }

    public static void register(final BedrockProtocol protocol) {
        // Integration with MultiStatePackets will be handled separately
    }

}