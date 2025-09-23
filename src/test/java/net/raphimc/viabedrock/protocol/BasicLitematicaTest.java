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
package net.raphimc.viabedrock.protocol;

import net.raphimc.viabedrock.protocol.storage.CarpetProtocolStorage;
import net.raphimc.viabedrock.protocol.storage.ServuxProtocolStorage;
import net.raphimc.viabedrock.protocol.storage.RecipeStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Basic functionality tests for Litematica protocol implementation
 * Phase 3: Quality Assurance & Testing
 */
public class BasicLitematicaTest {

    @Test
    @DisplayName("CarpetProtocolStorage should initialize correctly")
    void testCarpetProtocolStorageInitialization() {
        CarpetProtocolStorage storage = new CarpetProtocolStorage();

        assertFalse(storage.isCarpetDetected());
        assertEquals(0, storage.getProtocolVersion());
        assertFalse(storage.isAccuratePlacementSupported());
        assertFalse(storage.isEasyPlaceToggleSupported());
    }

    @Test
    @DisplayName("CarpetProtocolStorage should detect Carpet protocol")
    void testCarpetProtocolDetection() {
        CarpetProtocolStorage storage = new CarpetProtocolStorage();

        // Test version 3 detection
        byte[] data = {3};
        storage.handleCarpetHello(data);

        assertTrue(storage.isCarpetDetected());
        assertEquals(3, storage.getProtocolVersion());
        assertTrue(storage.isAccuratePlacementSupported());
        assertTrue(storage.isEasyPlaceToggleSupported());
    }

    @Test
    @DisplayName("ServuxProtocolStorage should initialize correctly")
    void testServuxProtocolStorageInitialization() {
        ServuxProtocolStorage storage = new ServuxProtocolStorage();

        assertFalse(storage.isServuxDetected());
        assertEquals(0, storage.getProtocolVersion());
        assertEquals(0, storage.getSupportedFeatures());
        assertEquals(0, storage.getPermissions());
    }

    @Test
    @DisplayName("ServuxProtocolStorage should manage transactions")
    void testServuxTransactionManagement() {
        ServuxProtocolStorage storage = new ServuxProtocolStorage();

        int transactionId = storage.getNextTransactionId();
        assertEquals(1, transactionId);

        assertFalse(storage.isTransactionActive(transactionId));
        storage.startTransaction(transactionId);
        assertTrue(storage.isTransactionActive(transactionId));

        storage.completeTransaction(transactionId);
        assertFalse(storage.isTransactionActive(transactionId));
    }

    @Test
    @DisplayName("ServuxProtocolStorage should cache entity data")
    void testServuxEntityDataCaching() {
        ServuxProtocolStorage storage = new ServuxProtocolStorage();

        long entityId = 12345L;
        byte[] testData = {1, 2, 3, 4, 5};

        storage.cacheEntityData(entityId, testData);

        byte[] retrieved = storage.getEntityData(entityId);
        assertArrayEquals(testData, retrieved);
        assertEquals(1, storage.getCachedEntityDataCount());
    }

    @Test
    @DisplayName("ServuxProtocolStorage should cache schematics")
    void testServuxSchematicCaching() {
        ServuxProtocolStorage storage = new ServuxProtocolStorage();

        String schematicName = "test_castle";
        byte[] data = "schematic_data".getBytes();

        storage.cacheSchematic(schematicName, data);

        byte[] retrieved = storage.getSchematic(schematicName);
        assertArrayEquals(data, retrieved);
        assertEquals(1, storage.getCachedSchematicCount());
    }

    @Test
    @DisplayName("RecipeStorage should store and retrieve recipes")
    void testRecipeStorage() {
        RecipeStorage storage = new RecipeStorage();

        String javaRecipeId = "minecraft:crafting_table";
        int bedrockNetworkId = 123;

        storage.storeRecipe(bedrockNetworkId, javaRecipeId);

        assertEquals(javaRecipeId, storage.getJavaRecipe(bedrockNetworkId));
        assertEquals(bedrockNetworkId, storage.getBedrockRecipe(javaRecipeId));
        assertEquals(1, storage.getRecipeCount());
    }

    @Test
    @DisplayName("RecipeStorage should handle recipe replacement")
    void testRecipeReplacement() {
        RecipeStorage storage = new RecipeStorage();

        String javaRecipeId = "minecraft:stone_sword";
        int originalBedrockId = 100;
        int newBedrockId = 200;

        // Add original mapping
        storage.storeRecipe(originalBedrockId, javaRecipeId);
        assertEquals(originalBedrockId, storage.getBedrockRecipe(javaRecipeId));

        // Replace with new mapping
        storage.storeRecipe(newBedrockId, javaRecipeId);
        assertEquals(newBedrockId, storage.getBedrockRecipe(javaRecipeId));

        // Original ID should no longer map
        assertNull(storage.getJavaRecipe(originalBedrockId));
        assertEquals(javaRecipeId, storage.getJavaRecipe(newBedrockId));
    }

    @Test
    @DisplayName("All storage classes should handle null input gracefully")
    void testNullInputHandling() {
        CarpetProtocolStorage carpetStorage = new CarpetProtocolStorage();
        ServuxProtocolStorage servuxStorage = new ServuxProtocolStorage();
        RecipeStorage recipeStorage = new RecipeStorage();

        // Test null handling
        assertDoesNotThrow(() -> carpetStorage.handleCarpetHello(null));
        assertDoesNotThrow(() -> servuxStorage.cacheEntityData(1L, null));
        assertDoesNotThrow(() -> servuxStorage.cacheSchematic("test", null));
        assertDoesNotThrow(() -> recipeStorage.storeRecipe(1, null));

        // States should remain valid
        assertFalse(carpetStorage.isCarpetDetected());
        assertEquals(0, servuxStorage.getCachedEntityDataCount());
        assertEquals(0, recipeStorage.getRecipeCount());
    }

    @Test
    @DisplayName("Performance test - basic operations should complete quickly")
    void testBasicPerformance() {
        final int iterations = 1000;
        RecipeStorage recipeStorage = new RecipeStorage();

        long startTime = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            recipeStorage.storeRecipe(i, "minecraft:recipe_" + i);
        }
        long endTime = System.nanoTime();

        long duration = endTime - startTime;
        long avgTimePerOperation = duration / iterations;

        // Should complete in reasonable time (< 50 microseconds per operation)
        assertTrue(avgTimePerOperation < 50_000L,
            "Recipe storage too slow: " + avgTimePerOperation + " ns per operation");

        assertEquals(iterations, recipeStorage.getRecipeCount());
    }
}