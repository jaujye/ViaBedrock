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
package net.raphimc.viabedrock.protocol.util;

import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import com.viaversion.viaversion.api.type.Types;
import com.viaversion.viaversion.protocols.v1_21_5to1_21_6.packet.ServerboundPackets1_21_6;
import net.raphimc.viabedrock.ViaBedrock;
import net.raphimc.viabedrock.api.model.container.Container;
import net.raphimc.viabedrock.api.util.PacketFactory;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.InventorySource;
import net.raphimc.viabedrock.protocol.data.ItemStackRequest;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.ContainerID;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.InventorySourceType;
import net.raphimc.viabedrock.protocol.data.enums.java.ClickType;
import net.raphimc.viabedrock.protocol.storage.InventoryTracker;
import net.raphimc.viabedrock.protocol.storage.RecipeStorage;

import java.util.logging.Level;

public class ItemStackRequestTranslator {

    public static boolean translateItemStackRequest(UserConnection user, ItemStackRequest request) {
        // Input validation
        final ValidationResult validationResult = validateRequest(user, request);
        if (!validationResult.isValid()) {
            logValidationError("Request validation failed", validationResult.getErrorMessage());
            return false;
        }

        final InventoryTracker inventoryTracker = user.get(InventoryTracker.class);

        try {
            for (ItemStackRequest.ItemStackRequestAction action : request.getActions()) {
                if (!translateAction(user, inventoryTracker, action)) {
                    logTranslationError("Failed to translate ItemStackRequest action", action.getType().toString());
                    return false;
                }
            }
            return true;
        } catch (ItemStackTranslationException e) {
            logTranslationError("ItemStack translation error", e.getMessage());
            return false;
        } catch (Exception e) {
            logUnexpectedError("Unexpected error during ItemStackRequest translation", e);
            return false;
        }
    }

    private static ValidationResult validateRequest(UserConnection user, ItemStackRequest request) {
        if (user == null) {
            return ValidationResult.invalid("UserConnection cannot be null");
        }

        if (request == null) {
            return ValidationResult.invalid("ItemStackRequest cannot be null");
        }

        final InventoryTracker inventoryTracker = user.get(InventoryTracker.class);
        if (inventoryTracker == null) {
            return ValidationResult.invalid("InventoryTracker not available in UserConnection");
        }

        if (request.getActions() == null) {
            return ValidationResult.invalid("ItemStackRequest actions cannot be null");
        }

        if (request.getActions().isEmpty()) {
            return ValidationResult.valid(); // Empty requests are valid (no-op)
        }

        // Validate individual actions
        for (ItemStackRequest.ItemStackRequestAction action : request.getActions()) {
            ValidationResult actionValidation = validateAction(action);
            if (!actionValidation.isValid()) {
                return ValidationResult.invalid("Action validation failed: " + actionValidation.getErrorMessage());
            }
        }

        return ValidationResult.valid();
    }

    private static ValidationResult validateAction(ItemStackRequest.ItemStackRequestAction action) {
        if (action == null) {
            return ValidationResult.invalid("Action cannot be null");
        }

        if (action.getType() == null) {
            return ValidationResult.invalid("Action type cannot be null");
        }

        // Type-specific validation
        switch (action.getType()) {
            case Take:
                return validateTakeAction((ItemStackRequest.TakeAction) action);
            case Place:
                return validatePlaceAction((ItemStackRequest.PlaceAction) action);
            case Swap:
                return validateSwapAction((ItemStackRequest.SwapAction) action);
            case Drop:
                return validateDropAction((ItemStackRequest.DropAction) action);
            case Destroy:
                return validateDestroyAction((ItemStackRequest.DestroyAction) action);
            case Consume:
                return validateConsumeAction((ItemStackRequest.ConsumeAction) action);
            case Create:
                return validateCreateAction((ItemStackRequest.CreateAction) action);
            case CraftRecipe:
                return validateCraftRecipeAction((ItemStackRequest.CraftRecipeAction) action);
            case CraftRecipeAuto:
                return validateCraftRecipeAutoAction((ItemStackRequest.CraftRecipeAutoAction) action);
            default:
                return ValidationResult.invalid("Unsupported action type: " + action.getType());
        }
    }

    private static ValidationResult validateTakeAction(ItemStackRequest.TakeAction action) {
        if (action.getSource() == null) {
            return ValidationResult.invalid("Take action source cannot be null");
        }
        if (action.getDestination() == null) {
            return ValidationResult.invalid("Take action destination cannot be null");
        }
        return validateInventorySource(action.getSource())
            .combine(validateInventorySource(action.getDestination()));
    }

    private static ValidationResult validatePlaceAction(ItemStackRequest.PlaceAction action) {
        if (action.getSource() == null) {
            return ValidationResult.invalid("Place action source cannot be null");
        }
        if (action.getDestination() == null) {
            return ValidationResult.invalid("Place action destination cannot be null");
        }
        return validateInventorySource(action.getSource())
            .combine(validateInventorySource(action.getDestination()));
    }

    private static ValidationResult validateSwapAction(ItemStackRequest.SwapAction action) {
        if (action.getSource() == null) {
            return ValidationResult.invalid("Swap action source cannot be null");
        }
        if (action.getDestination() == null) {
            return ValidationResult.invalid("Swap action destination cannot be null");
        }
        return validateInventorySource(action.getSource())
            .combine(validateInventorySource(action.getDestination()));
    }

    private static ValidationResult validateDropAction(ItemStackRequest.DropAction action) {
        if (action.getSource() == null) {
            return ValidationResult.invalid("Drop action source cannot be null");
        }
        return validateInventorySource(action.getSource());
    }

    private static ValidationResult validateDestroyAction(ItemStackRequest.DestroyAction action) {
        if (action.getSource() == null) {
            return ValidationResult.invalid("Destroy action source cannot be null");
        }
        return validateInventorySource(action.getSource());
    }

    private static ValidationResult validateConsumeAction(ItemStackRequest.ConsumeAction action) {
        if (action.getSource() == null) {
            return ValidationResult.invalid("Consume action source cannot be null");
        }
        return validateInventorySource(action.getSource());
    }

    private static ValidationResult validateCreateAction(ItemStackRequest.CreateAction action) {
        // Create actions typically don't have specific validation requirements
        return ValidationResult.valid();
    }

    private static ValidationResult validateCraftRecipeAction(ItemStackRequest.CraftRecipeAction action) {
        if (action.getRepetitions() < 0) {
            return ValidationResult.invalid("Craft recipe repetitions cannot be negative");
        }
        if (action.getRepetitions() > 64) {
            return ValidationResult.invalid("Craft recipe repetitions exceed maximum (64)");
        }
        return ValidationResult.valid();
    }

    private static ValidationResult validateCraftRecipeAutoAction(ItemStackRequest.CraftRecipeAutoAction action) {
        if (action.getRepetitions() < 0) {
            return ValidationResult.invalid("Auto craft recipe repetitions cannot be negative");
        }
        if (action.getRepetitions() > 64) {
            return ValidationResult.invalid("Auto craft recipe repetitions exceed maximum (64)");
        }
        return ValidationResult.valid();
    }

    private static ValidationResult validateInventorySource(InventorySource source) {
        if (source.getType() == null) {
            return ValidationResult.invalid("Inventory source type cannot be null");
        }
        if (source.getSlot() < 0) {
            return ValidationResult.invalid("Inventory source slot cannot be negative");
        }
        if (source.getSlot() > 255) {
            return ValidationResult.invalid("Inventory source slot exceeds maximum (255)");
        }
        return ValidationResult.valid();
    }

    private static void logValidationError(String message, String details) {
        ViaBedrock.getPlatform().getLogger().log(Level.WARNING,
            "[ItemStackRequestTranslator] Validation Error: " + message + " - " + details);
    }

    private static void logTranslationError(String message, String details) {
        ViaBedrock.getPlatform().getLogger().log(Level.WARNING,
            "[ItemStackRequestTranslator] Translation Error: " + message + " - " + details);
    }

    private static void logUnexpectedError(String message, Exception e) {
        ViaBedrock.getPlatform().getLogger().log(Level.SEVERE,
            "[ItemStackRequestTranslator] Unexpected Error: " + message, e);
    }

    // Custom exception for translation-specific errors
    private static class ItemStackTranslationException extends Exception {
        public ItemStackTranslationException(String message) {
            super(message);
        }

        public ItemStackTranslationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // Validation result class
    private static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult invalid(String errorMessage) {
            return new ValidationResult(false, errorMessage);
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public ValidationResult combine(ValidationResult other) {
            if (!this.valid) {
                return this;
            }
            return other;
        }
    }

    private static boolean translateAction(UserConnection user, InventoryTracker inventoryTracker,
                                         ItemStackRequest.ItemStackRequestAction action) throws ItemStackTranslationException {
        try {
            switch (action.getType()) {
                case Take:
                    return translateTakeAction(user, inventoryTracker, (ItemStackRequest.TakeAction) action);
                case Place:
                    return translatePlaceAction(user, inventoryTracker, (ItemStackRequest.PlaceAction) action);
                case Swap:
                    return translateSwapAction(user, inventoryTracker, (ItemStackRequest.SwapAction) action);
                case Drop:
                    return translateDropAction(user, inventoryTracker, (ItemStackRequest.DropAction) action);
                case Destroy:
                    return translateDestroyAction(user, inventoryTracker, (ItemStackRequest.DestroyAction) action);
                case Consume:
                    return translateConsumeAction(user, inventoryTracker, (ItemStackRequest.ConsumeAction) action);
                case Create:
                    return translateCreateAction(user, inventoryTracker, (ItemStackRequest.CreateAction) action);
                case CraftRecipe:
                    return translateCraftRecipeAction(user, inventoryTracker, (ItemStackRequest.CraftRecipeAction) action);
                case CraftRecipeAuto:
                    return translateCraftRecipeAutoAction(user, inventoryTracker, (ItemStackRequest.CraftRecipeAutoAction) action);
                default:
                    throw new ItemStackTranslationException("Unhandled ItemStackRequest action type: " + action.getType());
            }
        } catch (ItemStackTranslationException e) {
            throw e;
        } catch (Exception e) {
            throw new ItemStackTranslationException("Error translating action " + action.getType(), e);
        }
    }

    private static boolean translateTakeAction(UserConnection user, InventoryTracker inventoryTracker,
                                             ItemStackRequest.TakeAction action) throws ItemStackTranslationException {
        final SlotMapping sourceMapping = getSlotMapping(inventoryTracker, action.getSource());
        final SlotMapping destMapping = getSlotMapping(inventoryTracker, action.getDestination());

        if (sourceMapping == null) {
            throw new ItemStackTranslationException("Take action failed: Cannot resolve source container for " + action.getSource().getType());
        }

        if (destMapping == null) {
            throw new ItemStackTranslationException("Take action failed: Cannot resolve destination container for " + action.getDestination().getType());
        }

        try {
            // Simulate a click to take items
            sendContainerClick(user, sourceMapping.container, sourceMapping.slot, 0, ClickType.PICKUP);

            if (!sourceMapping.equals(destMapping)) {
                sendContainerClick(user, destMapping.container, destMapping.slot, 0, ClickType.PICKUP);
            }

            return true;
        } catch (Exception e) {
            throw new ItemStackTranslationException("Take action failed during packet sending", e);
        }
    }

    private static boolean translatePlaceAction(UserConnection user, InventoryTracker inventoryTracker,
                                              ItemStackRequest.PlaceAction action) throws Exception {
        final SlotMapping sourceMapping = getSlotMapping(inventoryTracker, action.getSource());
        final SlotMapping destMapping = getSlotMapping(inventoryTracker, action.getDestination());

        if (sourceMapping == null || destMapping == null) {
            return false;
        }

        // For place action, we typically right-click to place one item
        sendContainerClick(user, destMapping.container, destMapping.slot, 1, ClickType.PICKUP);

        return true;
    }

    private static boolean translateSwapAction(UserConnection user, InventoryTracker inventoryTracker,
                                             ItemStackRequest.SwapAction action) throws Exception {
        final SlotMapping sourceMapping = getSlotMapping(inventoryTracker, action.getSource());
        final SlotMapping destMapping = getSlotMapping(inventoryTracker, action.getDestination());

        if (sourceMapping == null || destMapping == null) {
            return false;
        }

        // Swap requires picking up source and placing at destination
        sendContainerClick(user, sourceMapping.container, sourceMapping.slot, 0, ClickType.PICKUP);
        sendContainerClick(user, destMapping.container, destMapping.slot, 0, ClickType.PICKUP);
        sendContainerClick(user, sourceMapping.container, sourceMapping.slot, 0, ClickType.PICKUP);

        return true;
    }

    private static boolean translateDropAction(UserConnection user, InventoryTracker inventoryTracker,
                                             ItemStackRequest.DropAction action) throws Exception {
        final SlotMapping sourceMapping = getSlotMapping(inventoryTracker, action.getSource());

        if (sourceMapping == null) {
            return false;
        }

        // Drop action simulates pressing Q or Ctrl+Q
        ClickType clickType = ClickType.THROW;
        sendContainerClick(user, sourceMapping.container, sourceMapping.slot, 0, clickType);

        return true;
    }

    private static boolean translateDestroyAction(UserConnection user, InventoryTracker inventoryTracker,
                                                ItemStackRequest.DestroyAction action) throws Exception {
        // Destroy actions typically happen in creative mode
        final SlotMapping sourceMapping = getSlotMapping(inventoryTracker, action.getSource());

        if (sourceMapping == null) {
            return false;
        }

        // In creative mode, items can be destroyed by clicking outside the inventory
        sendContainerClick(user, sourceMapping.container, -999, 0, ClickType.PICKUP);

        return true;
    }

    private static boolean translateConsumeAction(UserConnection user, InventoryTracker inventoryTracker,
                                                ItemStackRequest.ConsumeAction action) throws Exception {
        // Consume actions are typically handled automatically by the server
        // No direct Java equivalent, so we just acknowledge it
        return true;
    }

    private static boolean translateCreateAction(UserConnection user, InventoryTracker inventoryTracker,
                                               ItemStackRequest.CreateAction action) throws Exception {
        // Create actions happen during crafting
        // The result should already be handled by crafting packets
        return true;
    }

    private static boolean translateCraftRecipeAction(UserConnection user, InventoryTracker inventoryTracker,
                                                    ItemStackRequest.CraftRecipeAction action) throws ItemStackTranslationException {
        final RecipeStorage recipeStorage = user.get(RecipeStorage.class);
        if (recipeStorage == null) {
            throw new ItemStackTranslationException("Craft recipe action failed: RecipeStorage not available in UserConnection");
        }

        final String javaRecipeId = recipeStorage.getJavaRecipe(action.getRecipeNetworkId());
        if (javaRecipeId == null) {
            throw new ItemStackTranslationException("Craft recipe action failed: Unknown recipe network ID " + action.getRecipeNetworkId());
        }

        // Get crafting container - for crafting recipes, we typically use container ID 0 (crafting table)
        final Container craftingContainer = inventoryTracker.getContainerClientbound((byte) ContainerID.CONTAINER_ID_NONE.getValue(), null, null);
        if (craftingContainer == null) {
            throw new ItemStackTranslationException("Craft recipe action failed: No crafting container available");
        }

        try {
            // Send recipe placement packet(s) for each repetition
            for (int i = 0; i < action.getRepetitions(); i++) {
                sendPlaceRecipePacket(user, craftingContainer, javaRecipeId, false);
            }

            // Log successful translation
            ViaBedrock.getPlatform().getLogger().log(Level.FINE,
                "[ItemStackRequestTranslator] Successfully translated craft recipe: " + javaRecipeId + " x" + action.getRepetitions());
            return true;
        } catch (Exception e) {
            throw new ItemStackTranslationException("Craft recipe action failed during packet sending for recipe " + javaRecipeId, e);
        }
    }

    private static boolean translateCraftRecipeAutoAction(UserConnection user, InventoryTracker inventoryTracker,
                                                        ItemStackRequest.CraftRecipeAutoAction action) throws ItemStackTranslationException {
        final RecipeStorage recipeStorage = user.get(RecipeStorage.class);
        if (recipeStorage == null) {
            throw new ItemStackTranslationException("Auto craft recipe action failed: RecipeStorage not available in UserConnection");
        }

        final String javaRecipeId = recipeStorage.getJavaRecipe(action.getRecipeNetworkId());
        if (javaRecipeId == null) {
            throw new ItemStackTranslationException("Auto craft recipe action failed: Unknown recipe network ID " + action.getRecipeNetworkId());
        }

        // Auto crafting typically uses shift-click behavior
        final Container craftingContainer = inventoryTracker.getContainerClientbound((byte) ContainerID.CONTAINER_ID_NONE.getValue(), null, null);
        if (craftingContainer == null) {
            throw new ItemStackTranslationException("Auto craft recipe action failed: No crafting container available");
        }

        try {
            // Send recipe placement packet with shift modifier for auto crafting
            for (int i = 0; i < action.getRepetitions(); i++) {
                sendPlaceRecipePacket(user, craftingContainer, javaRecipeId, true);
            }

            // Log successful translation
            ViaBedrock.getPlatform().getLogger().log(Level.FINE,
                "[ItemStackRequestTranslator] Successfully translated auto craft recipe: " + javaRecipeId + " x" + action.getRepetitions());
            return true;
        } catch (Exception e) {
            throw new ItemStackTranslationException("Auto craft recipe action failed during packet sending for recipe " + javaRecipeId, e);
        }
    }

    private static void sendPlaceRecipePacket(UserConnection user, Container container, String recipeId, boolean shiftDown) throws Exception {
        final PacketWrapper placeRecipe = PacketWrapper.create(ServerboundPackets1_21_6.PLACE_RECIPE, user);
        placeRecipe.write(Types.VAR_INT, (int) container.javaContainerId()); // container id
        placeRecipe.write(Types.STRING, recipeId); // recipe ResourceLocation
        placeRecipe.write(Types.BOOLEAN, shiftDown); // shift key state (for auto crafting)
        placeRecipe.sendToServer(BedrockProtocol.class);
    }

    private static SlotMapping getSlotMapping(InventoryTracker inventoryTracker, InventorySource source) {
        Container container = null;
        int javaSlot = -1;

        switch (source.getType()) {
            case ContainerInventory:
                container = inventoryTracker.getContainerClientbound(source.getContainerId(), null, null);
                if (container != null) {
                    javaSlot = container.javaSlot(source.getSlot());
                }
                break;
            case GlobalInventory:
                // Global inventory refers to player inventory
                if (source.getContainerId() == ContainerID.CONTAINER_ID_INVENTORY.getValue()) {
                    container = inventoryTracker.getInventoryContainer();
                    javaSlot = convertBedrockToJavaInventorySlot(source.getSlot());
                } else if (source.getContainerId() == ContainerID.CONTAINER_ID_OFFHAND.getValue()) {
                    container = inventoryTracker.getInventoryContainer();
                    javaSlot = 45; // Java offhand slot
                } else if (source.getContainerId() == ContainerID.CONTAINER_ID_ARMOR.getValue()) {
                    container = inventoryTracker.getInventoryContainer();
                    javaSlot = convertBedrockToJavaArmorSlot(source.getSlot());
                }
                break;
            case WorldInteraction:
                // World interactions like dropping items
                break;
            case CreativeInventory:
                // Creative inventory access
                break;
        }

        return container != null && javaSlot >= 0 ? new SlotMapping(container, javaSlot) : null;
    }

    private static int convertBedrockToJavaInventorySlot(int bedrockSlot) {
        // Bedrock inventory slots 0-8 are hotbar (Java 36-44)
        if (bedrockSlot >= 0 && bedrockSlot <= 8) {
            return 36 + bedrockSlot;
        }
        // Bedrock inventory slots 9-35 are main inventory (Java 9-35)
        if (bedrockSlot >= 9 && bedrockSlot <= 35) {
            return bedrockSlot;
        }
        return -1;
    }

    private static int convertBedrockToJavaArmorSlot(int bedrockSlot) {
        // Bedrock: 0=helmet, 1=chestplate, 2=leggings, 3=boots
        // Java: 39=helmet, 38=chestplate, 37=leggings, 36=boots
        switch (bedrockSlot) {
            case 0: return 39; // helmet
            case 1: return 38; // chestplate
            case 2: return 37; // leggings
            case 3: return 36; // boots
            default: return -1;
        }
    }

    private static void sendContainerClick(UserConnection user, Container container, int slot, int button, ClickType clickType) throws Exception {
        final PacketWrapper containerClick = PacketWrapper.create(ServerboundPackets1_21_6.CONTAINER_CLICK, user);
        containerClick.write(Types.VAR_INT, (int) container.javaContainerId()); // container id
        containerClick.write(Types.VAR_INT, 0); // revision
        containerClick.write(Types.SHORT, (short) slot); // slot
        containerClick.write(Types.BYTE, (byte) button); // button
        containerClick.write(Types.VAR_INT, clickType.ordinal()); // action
        containerClick.sendToServer(BedrockProtocol.class);
    }

    private static class SlotMapping {
        final Container container;
        final int slot;

        SlotMapping(Container container, int slot) {
            this.container = container;
            this.slot = slot;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            SlotMapping that = (SlotMapping) o;
            return slot == that.slot && container.equals(that.container);
        }

        @Override
        public int hashCode() {
            return 31 * container.hashCode() + slot;
        }
    }
}