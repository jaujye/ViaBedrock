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
package net.raphimc.viabedrock.protocol.types;

import com.viaversion.viaversion.api.type.Type;
import io.netty.buffer.ByteBuf;
import net.raphimc.viabedrock.protocol.data.InventorySource;
import net.raphimc.viabedrock.protocol.data.ItemStackRequest;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.InventorySourceType;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.ItemStackRequestActionType;

import java.util.ArrayList;
import java.util.List;

public class ItemStackRequestType extends Type<ItemStackRequest> {

    public ItemStackRequestType() {
        super(ItemStackRequest.class);
    }

    @Override
    public ItemStackRequest read(ByteBuf buffer) {
        final int requestId = BedrockTypes.VAR_INT.read(buffer);
        final int actionCount = BedrockTypes.UNSIGNED_VAR_INT.read(buffer);
        final List<ItemStackRequest.ItemStackRequestAction> actions = new ArrayList<>(actionCount);

        for (int i = 0; i < actionCount; i++) {
            final ItemStackRequestActionType actionType = ItemStackRequestActionType.getByValue(buffer.readByte());
            final ItemStackRequest.ItemStackRequestAction action = readAction(buffer, actionType);
            if (action != null) {
                actions.add(action);
            }
        }

        final String[] filterStrings = BedrockTypes.STRING_ARRAY.read(buffer);
        final int textProcessingEventOrigin = BedrockTypes.VAR_INT.read(buffer);

        return new ItemStackRequest(requestId, actions, filterStrings, textProcessingEventOrigin);
    }

    @Override
    public void write(ByteBuf buffer, ItemStackRequest value) {
        BedrockTypes.VAR_INT.write(buffer, value.getRequestId());
        BedrockTypes.UNSIGNED_VAR_INT.write(buffer, value.getActions().size());

        for (ItemStackRequest.ItemStackRequestAction action : value.getActions()) {
            buffer.writeByte(action.getType().getValue());
            writeAction(buffer, action);
        }

        BedrockTypes.STRING_ARRAY.write(buffer, value.getFilterStrings());
        BedrockTypes.VAR_INT.write(buffer, value.getTextProcessingEventOrigin());
    }

    private ItemStackRequest.ItemStackRequestAction readAction(ByteBuf buffer, ItemStackRequestActionType actionType) {
        switch (actionType) {
            case Take:
                return new ItemStackRequest.TakeAction(
                        buffer.readByte(),
                        readInventorySource(buffer),
                        readInventorySource(buffer)
                );
            case Place:
                return new ItemStackRequest.PlaceAction(
                        buffer.readByte(),
                        readInventorySource(buffer),
                        readInventorySource(buffer)
                );
            case Swap:
                return new ItemStackRequest.SwapAction(
                        readInventorySource(buffer),
                        readInventorySource(buffer)
                );
            case Drop:
                return new ItemStackRequest.DropAction(
                        buffer.readByte(),
                        readInventorySource(buffer),
                        buffer.readBoolean()
                );
            case Destroy:
                return new ItemStackRequest.DestroyAction(
                        buffer.readByte(),
                        readInventorySource(buffer)
                );
            case Consume:
                return new ItemStackRequest.ConsumeAction(
                        buffer.readByte(),
                        readInventorySource(buffer)
                );
            case Create:
                return new ItemStackRequest.CreateAction(buffer.readByte());
            case CraftRecipe:
                return new ItemStackRequest.CraftRecipeAction(
                        BedrockTypes.UNSIGNED_VAR_INT.read(buffer),
                        buffer.readByte()
                );
            case CraftRecipeAuto:
                final int recipeNetworkId = BedrockTypes.UNSIGNED_VAR_INT.read(buffer);
                final byte repetitions = buffer.readByte();
                final int ingredientCount = buffer.readByte() & 0xFF;
                final byte[] ingredientStackIds = new byte[ingredientCount];
                buffer.readBytes(ingredientStackIds);
                return new ItemStackRequest.CraftRecipeAutoAction(recipeNetworkId, repetitions, ingredientStackIds);
            default:
                // Skip unknown action types
                return null;
        }
    }

    private void writeAction(ByteBuf buffer, ItemStackRequest.ItemStackRequestAction action) {
        switch (action.getType()) {
            case Take:
                ItemStackRequest.TakeAction takeAction = (ItemStackRequest.TakeAction) action;
                buffer.writeByte(takeAction.getCount());
                writeInventorySource(buffer, takeAction.getSource());
                writeInventorySource(buffer, takeAction.getDestination());
                break;
            case Place:
                ItemStackRequest.PlaceAction placeAction = (ItemStackRequest.PlaceAction) action;
                buffer.writeByte(placeAction.getCount());
                writeInventorySource(buffer, placeAction.getSource());
                writeInventorySource(buffer, placeAction.getDestination());
                break;
            case Swap:
                ItemStackRequest.SwapAction swapAction = (ItemStackRequest.SwapAction) action;
                writeInventorySource(buffer, swapAction.getSource());
                writeInventorySource(buffer, swapAction.getDestination());
                break;
            case Drop:
                ItemStackRequest.DropAction dropAction = (ItemStackRequest.DropAction) action;
                buffer.writeByte(dropAction.getCount());
                writeInventorySource(buffer, dropAction.getSource());
                buffer.writeBoolean(dropAction.isRandomly());
                break;
            case Destroy:
                ItemStackRequest.DestroyAction destroyAction = (ItemStackRequest.DestroyAction) action;
                buffer.writeByte(destroyAction.getCount());
                writeInventorySource(buffer, destroyAction.getSource());
                break;
            case Consume:
                ItemStackRequest.ConsumeAction consumeAction = (ItemStackRequest.ConsumeAction) action;
                buffer.writeByte(consumeAction.getCount());
                writeInventorySource(buffer, consumeAction.getSource());
                break;
            case Create:
                ItemStackRequest.CreateAction createAction = (ItemStackRequest.CreateAction) action;
                buffer.writeByte(createAction.getResultSlot());
                break;
            case CraftRecipe:
                ItemStackRequest.CraftRecipeAction craftAction = (ItemStackRequest.CraftRecipeAction) action;
                BedrockTypes.UNSIGNED_VAR_INT.write(buffer, craftAction.getRecipeNetworkId());
                buffer.writeByte(craftAction.getRepetitions());
                break;
            case CraftRecipeAuto:
                ItemStackRequest.CraftRecipeAutoAction craftAutoAction = (ItemStackRequest.CraftRecipeAutoAction) action;
                BedrockTypes.UNSIGNED_VAR_INT.write(buffer, craftAutoAction.getRecipeNetworkId());
                buffer.writeByte(craftAutoAction.getRepetitions());
                buffer.writeByte(craftAutoAction.getIngredientStackIds().length);
                buffer.writeBytes(craftAutoAction.getIngredientStackIds());
                break;
        }
    }

    private InventorySource readInventorySource(ByteBuf buffer) {
        final InventorySourceType type = InventorySourceType.getByValue(BedrockTypes.UNSIGNED_VAR_INT.read(buffer));
        final byte containerId = buffer.readByte();
        final int slot = BedrockTypes.UNSIGNED_VAR_INT.read(buffer);
        final int flags = BedrockTypes.UNSIGNED_VAR_INT.read(buffer);
        return new InventorySource(type, containerId, slot, flags);
    }

    private void writeInventorySource(ByteBuf buffer, InventorySource source) {
        BedrockTypes.UNSIGNED_VAR_INT.write(buffer, source.getType().getValue());
        buffer.writeByte(source.getContainerId());
        BedrockTypes.UNSIGNED_VAR_INT.write(buffer, source.getSlot());
        BedrockTypes.UNSIGNED_VAR_INT.write(buffer, source.getFlags());
    }
}