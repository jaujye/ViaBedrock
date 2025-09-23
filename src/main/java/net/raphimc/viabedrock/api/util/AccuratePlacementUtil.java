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
package net.raphimc.viabedrock.api.util;

import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.minecraft.BlockPosition;
import net.raphimc.viabedrock.api.model.BlockState;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.enums.Direction;
import net.raphimc.viabedrock.protocol.model.Position3f;
import net.raphimc.viabedrock.protocol.storage.CarpetProtocolStorage;
import net.raphimc.viabedrock.protocol.storage.ChunkTracker;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AccuratePlacementUtil {

    public static int calculateAccurateBlockState(final BlockPosition position, final Direction face,
                                                  final Position3f clickPosition, final UserConnection user) {
        final CarpetProtocolStorage carpetStorage = user.get(CarpetProtocolStorage.class);
        final ChunkTracker chunkTracker = user.get(ChunkTracker.class);

        if (carpetStorage == null || !carpetStorage.isAccuratePlacementSupported()) {
            return getBasicBlockState(position, chunkTracker);
        }

        final int baseBlockState = getBasicBlockState(position, chunkTracker);

        return calculateDirectionalProperties(baseBlockState, face, clickPosition, chunkTracker);
    }

    private static int getBasicBlockState(final BlockPosition position, final ChunkTracker chunkTracker) {
        return chunkTracker.getJavaBlockState(position);
    }

    private static int calculateDirectionalProperties(final int baseBlockState, final Direction face,
                                                    final Position3f clickPosition, final ChunkTracker chunkTracker) {
        return applyStairDirection(baseBlockState, face, clickPosition, chunkTracker);
    }

    private static int applyStairDirection(final int baseBlockState, final Direction face,
                                         final Position3f clickPosition, final ChunkTracker chunkTracker) {
        final String blockName = getBlockName(baseBlockState, chunkTracker);

        if (!blockName.contains("stairs")) {
            return applySlabeDirection(baseBlockState, face, clickPosition, chunkTracker);
        }

        final Direction facing = calculateStairFacing(face, clickPosition);
        final String half = clickPosition.y() > 0.5f ? "top" : "bottom";

        return getBlockStateWithProperties(blockName, "facing=" + facing.name().toLowerCase() + ",half=" + half, chunkTracker);
    }

    private static int applySlabeDirection(final int baseBlockState, final Direction face,
                                         final Position3f clickPosition, final ChunkTracker chunkTracker) {
        final String blockName = getBlockName(baseBlockState, chunkTracker);

        if (!blockName.contains("slab")) {
            return applyLogDirection(baseBlockState, face, chunkTracker);
        }

        final String type = face == Direction.UP || (face != Direction.DOWN && clickPosition.y() > 0.5f) ? "top" : "bottom";

        return getBlockStateWithProperties(blockName, "type=" + type, chunkTracker);
    }

    private static int applyLogDirection(final int baseBlockState, final Direction face, final ChunkTracker chunkTracker) {
        final String blockName = getBlockName(baseBlockState, chunkTracker);

        if (!blockName.contains("log")) {
            return baseBlockState;
        }

        final String axis = switch (face) {
            case UP, DOWN -> "y";
            case NORTH, SOUTH -> "z";
            case EAST, WEST -> "x";
        };

        return getBlockStateWithProperties(blockName, "axis=" + axis, chunkTracker);
    }

    private static Direction calculateStairFacing(final Direction face, final Position3f clickPosition) {
        if (face == Direction.UP || face == Direction.DOWN) {
            if (clickPosition.x() > 0.5f) {
                return clickPosition.z() > 0.5f ? Direction.NORTH : Direction.SOUTH;
            } else {
                return clickPosition.z() > 0.5f ? Direction.EAST : Direction.WEST;
            }
        }
        return getOppositeDirection(face);
    }

    private static Direction getOppositeDirection(final Direction direction) {
        return switch (direction) {
            case UP -> Direction.DOWN;
            case DOWN -> Direction.UP;
            case NORTH -> Direction.SOUTH;
            case SOUTH -> Direction.NORTH;
            case EAST -> Direction.WEST;
            case WEST -> Direction.EAST;
        };
    }

    private static String getBlockName(final int javaBlockStateId, final ChunkTracker chunkTracker) {
        try {
            final BlockState blockState = BedrockProtocol.MAPPINGS.getJavaBlockStates().inverse().get(javaBlockStateId);
            return blockState != null ? blockState.namespacedIdentifier() : "minecraft:air";
        } catch (Exception e) {
            return "minecraft:air";
        }
    }

    private static int getBlockStateWithProperties(final String blockName, final String properties, final ChunkTracker chunkTracker) {
        try {
            final BlockState baseState = new BlockState(blockName, Collections.emptyMap());

            if (properties == null || properties.isEmpty()) {
                return BedrockProtocol.MAPPINGS.getJavaBlockStates().getOrDefault(baseState, 0);
            }

            final Map<String, String> propertyMap = parseProperties(properties);
            final BlockState stateWithProperties = baseState.withProperties(propertyMap);

            return BedrockProtocol.MAPPINGS.getJavaBlockStates().getOrDefault(stateWithProperties, 0);
        } catch (Exception e) {
            return 0;
        }
    }

    private static Map<String, String> parseProperties(final String properties) {
        final Map<String, String> propertyMap = new HashMap<>();
        final String[] propertyPairs = properties.split(",");

        for (String pair : propertyPairs) {
            final String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                propertyMap.put(keyValue[0].trim(), keyValue[1].trim());
            }
        }

        return propertyMap;
    }

}