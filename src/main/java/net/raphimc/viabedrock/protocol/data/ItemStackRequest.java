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
package net.raphimc.viabedrock.protocol.data;

import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.ItemStackRequestActionType;

import java.util.List;

public class ItemStackRequest {

    private final int requestId;
    private final List<ItemStackRequestAction> actions;
    private final String[] filterStrings;
    private final int textProcessingEventOrigin;

    public ItemStackRequest(int requestId, List<ItemStackRequestAction> actions, String[] filterStrings, int textProcessingEventOrigin) {
        this.requestId = requestId;
        this.actions = actions;
        this.filterStrings = filterStrings;
        this.textProcessingEventOrigin = textProcessingEventOrigin;
    }

    public int getRequestId() {
        return requestId;
    }

    public List<ItemStackRequestAction> getActions() {
        return actions;
    }

    public String[] getFilterStrings() {
        return filterStrings;
    }

    public int getTextProcessingEventOrigin() {
        return textProcessingEventOrigin;
    }

    public static abstract class ItemStackRequestAction {
        private final ItemStackRequestActionType type;

        protected ItemStackRequestAction(ItemStackRequestActionType type) {
            this.type = type;
        }

        public ItemStackRequestActionType getType() {
            return type;
        }
    }

    public static class TakeAction extends ItemStackRequestAction {
        private final byte count;
        private final InventorySource source;
        private final InventorySource destination;

        public TakeAction(byte count, InventorySource source, InventorySource destination) {
            super(ItemStackRequestActionType.Take);
            this.count = count;
            this.source = source;
            this.destination = destination;
        }

        public byte getCount() { return count; }
        public InventorySource getSource() { return source; }
        public InventorySource getDestination() { return destination; }
    }

    public static class PlaceAction extends ItemStackRequestAction {
        private final byte count;
        private final InventorySource source;
        private final InventorySource destination;

        public PlaceAction(byte count, InventorySource source, InventorySource destination) {
            super(ItemStackRequestActionType.Place);
            this.count = count;
            this.source = source;
            this.destination = destination;
        }

        public byte getCount() { return count; }
        public InventorySource getSource() { return source; }
        public InventorySource getDestination() { return destination; }
    }

    public static class SwapAction extends ItemStackRequestAction {
        private final InventorySource source;
        private final InventorySource destination;

        public SwapAction(InventorySource source, InventorySource destination) {
            super(ItemStackRequestActionType.Swap);
            this.source = source;
            this.destination = destination;
        }

        public InventorySource getSource() { return source; }
        public InventorySource getDestination() { return destination; }
    }

    public static class DropAction extends ItemStackRequestAction {
        private final byte count;
        private final InventorySource source;
        private final boolean randomly;

        public DropAction(byte count, InventorySource source, boolean randomly) {
            super(ItemStackRequestActionType.Drop);
            this.count = count;
            this.source = source;
            this.randomly = randomly;
        }

        public byte getCount() { return count; }
        public InventorySource getSource() { return source; }
        public boolean isRandomly() { return randomly; }
    }

    public static class DestroyAction extends ItemStackRequestAction {
        private final byte count;
        private final InventorySource source;

        public DestroyAction(byte count, InventorySource source) {
            super(ItemStackRequestActionType.Destroy);
            this.count = count;
            this.source = source;
        }

        public byte getCount() { return count; }
        public InventorySource getSource() { return source; }
    }

    public static class ConsumeAction extends ItemStackRequestAction {
        private final byte count;
        private final InventorySource source;

        public ConsumeAction(byte count, InventorySource source) {
            super(ItemStackRequestActionType.Consume);
            this.count = count;
            this.source = source;
        }

        public byte getCount() { return count; }
        public InventorySource getSource() { return source; }
    }

    public static class CreateAction extends ItemStackRequestAction {
        private final byte resultSlot;

        public CreateAction(byte resultSlot) {
            super(ItemStackRequestActionType.Create);
            this.resultSlot = resultSlot;
        }

        public byte getResultSlot() { return resultSlot; }
    }

    public static class CraftRecipeAction extends ItemStackRequestAction {
        private final int recipeNetworkId;
        private final byte repetitions;

        public CraftRecipeAction(int recipeNetworkId, byte repetitions) {
            super(ItemStackRequestActionType.CraftRecipe);
            this.recipeNetworkId = recipeNetworkId;
            this.repetitions = repetitions;
        }

        public int getRecipeNetworkId() { return recipeNetworkId; }
        public byte getRepetitions() { return repetitions; }
    }

    public static class CraftRecipeAutoAction extends ItemStackRequestAction {
        private final int recipeNetworkId;
        private final byte repetitions;
        private final byte[] ingredientStackIds;

        public CraftRecipeAutoAction(int recipeNetworkId, byte repetitions, byte[] ingredientStackIds) {
            super(ItemStackRequestActionType.CraftRecipeAuto);
            this.recipeNetworkId = recipeNetworkId;
            this.repetitions = repetitions;
            this.ingredientStackIds = ingredientStackIds;
        }

        public int getRecipeNetworkId() { return recipeNetworkId; }
        public byte getRepetitions() { return repetitions; }
        public byte[] getIngredientStackIds() { return ingredientStackIds; }
    }
}