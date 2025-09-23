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
package net.raphimc.viabedrock.protocol.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for ServuxProtocolStorage
 * Phase 3: Quality Assurance & Testing
 */
public class ServuxProtocolStorageTest {

    private ServuxProtocolStorage storage;

    @BeforeEach
    void setUp() {
        storage = new ServuxProtocolStorage();
    }

    @Nested
    @DisplayName("Initial State Tests")
    class InitialStateTests {

        @Test
        @DisplayName("Should initialize with Servux not detected")
        void shouldInitializeWithServuxNotDetected() {
            assertFalse(storage.isServuxDetected());
            assertEquals(0, storage.getProtocolVersion());
            assertEquals(0, storage.getSupportedFeatures());
            assertEquals(0, storage.getPermissions());
        }

        @Test
        @DisplayName("Should initialize transaction counter")
        void shouldInitializeTransactionCounter() {
            int firstId = storage.getNextTransactionId();
            int secondId = storage.getNextTransactionId();

            assertEquals(1, firstId);
            assertEquals(2, secondId);
            assertTrue(secondId > firstId);
        }

        @Test
        @DisplayName("Should initialize empty caches")
        void shouldInitializeEmptyCaches() {
            assertEquals(0, storage.getCachedEntityDataCount());
            assertEquals(0, storage.getCachedSchematicCount());
            assertNull(storage.getEntityData(123L));
            assertNull(storage.getSchematic("test"));
        }
    }

    @Nested
    @DisplayName("Servux Detection Tests")
    class ServuxDetectionTests {

        @Test
        @DisplayName("Should detect Servux and set protocol version")
        void shouldDetectServuxAndSetProtocolVersion() {
            storage.setServuxDetected(true);
            storage.setProtocolVersion(3);

            assertTrue(storage.isServuxDetected());
            assertEquals(3, storage.getProtocolVersion());
        }

        @Test
        @DisplayName("Should handle protocol version changes")
        void shouldHandleProtocolVersionChanges() {
            storage.setProtocolVersion(2);
            assertEquals(2, storage.getProtocolVersion());

            storage.setProtocolVersion(3);
            assertEquals(3, storage.getProtocolVersion());
        }
    }

    @Nested
    @DisplayName("Feature Support Tests")
    class FeatureSupportTests {

        @Test
        @DisplayName("Should check feature support correctly")
        void shouldCheckFeatureSupportCorrectly() {
            storage.setServuxDetected(true);
            storage.setSupportedFeatures(
                ServuxProtocolStorage.FEATURE_ENTITY_DATA_SYNC |
                ServuxProtocolStorage.FEATURE_SCHEMATIC_OPERATIONS
            );

            assertTrue(storage.supportsFeature(ServuxProtocolStorage.FEATURE_ENTITY_DATA_SYNC));
            assertTrue(storage.supportsFeature(ServuxProtocolStorage.FEATURE_SCHEMATIC_OPERATIONS));
            assertFalse(storage.supportsFeature(ServuxProtocolStorage.FEATURE_ACCURATE_PLACEMENT));
            assertFalse(storage.supportsFeature(ServuxProtocolStorage.FEATURE_PERMISSION_SYSTEM));
        }

        @Test
        @DisplayName("Should require Servux detection for feature support")
        void shouldRequireServuxDetectionForFeatureSupport() {
            storage.setServuxDetected(false);
            storage.setSupportedFeatures(ServuxProtocolStorage.FEATURE_ENTITY_DATA_SYNC);

            assertFalse(storage.supportsFeature(ServuxProtocolStorage.FEATURE_ENTITY_DATA_SYNC));
        }

        @Test
        @DisplayName("Should check permissions correctly")
        void shouldCheckPermissionsCorrectly() {
            storage.setPermissions(
                ServuxProtocolStorage.PERMISSION_UPLOAD_SCHEMATICS |
                ServuxProtocolStorage.PERMISSION_ENTITY_DATA
            );

            assertTrue(storage.hasPermission(ServuxProtocolStorage.PERMISSION_UPLOAD_SCHEMATICS));
            assertTrue(storage.hasPermission(ServuxProtocolStorage.PERMISSION_ENTITY_DATA));
            assertFalse(storage.hasPermission(ServuxProtocolStorage.PERMISSION_DOWNLOAD_SCHEMATICS));
            assertFalse(storage.hasPermission(ServuxProtocolStorage.PERMISSION_ACCURATE_PLACEMENT));
        }
    }

    @Nested
    @DisplayName("Transaction Management Tests")
    class TransactionManagementTests {

        @Test
        @DisplayName("Should manage transactions correctly")
        void shouldManageTransactionsCorrectly() {
            int transactionId = storage.getNextTransactionId();

            assertFalse(storage.isTransactionActive(transactionId));

            storage.startTransaction(transactionId);
            assertTrue(storage.isTransactionActive(transactionId));

            storage.completeTransaction(transactionId);
            assertFalse(storage.isTransactionActive(transactionId));
        }

        @Test
        @DisplayName("Should handle multiple concurrent transactions")
        void shouldHandleMultipleConcurrentTransactions() {
            int id1 = storage.getNextTransactionId();
            int id2 = storage.getNextTransactionId();
            int id3 = storage.getNextTransactionId();

            storage.startTransaction(id1);
            storage.startTransaction(id2);
            storage.startTransaction(id3);

            assertTrue(storage.isTransactionActive(id1));
            assertTrue(storage.isTransactionActive(id2));
            assertTrue(storage.isTransactionActive(id3));

            storage.completeTransaction(id2);

            assertTrue(storage.isTransactionActive(id1));
            assertFalse(storage.isTransactionActive(id2));
            assertTrue(storage.isTransactionActive(id3));
        }

        @Test
        @DisplayName("Should cleanup expired transactions")
        void shouldCleanupExpiredTransactions() throws InterruptedException {
            int transactionId = storage.getNextTransactionId();
            storage.startTransaction(transactionId);

            assertTrue(storage.isTransactionActive(transactionId));

            // Wait a short time
            Thread.sleep(100);

            // Cleanup with very short timeout
            storage.cleanupExpiredTransactions(50);

            assertFalse(storage.isTransactionActive(transactionId));
        }

        @RepeatedTest(10)
        @DisplayName("Should generate unique transaction IDs")
        void shouldGenerateUniqueTransactionIds() {
            int id1 = storage.getNextTransactionId();
            int id2 = storage.getNextTransactionId();

            assertNotEquals(id1, id2);
            assertTrue(id2 > id1);
        }
    }

    @Nested
    @DisplayName("Entity Data Cache Tests")
    class EntityDataCacheTests {

        @Test
        @DisplayName("Should cache and retrieve entity data")
        void shouldCacheAndRetrieveEntityData() {
            long entityId = 12345L;
            byte[] testData = {1, 2, 3, 4, 5};

            storage.cacheEntityData(entityId, testData);

            byte[] retrieved = storage.getEntityData(entityId);
            assertArrayEquals(testData, retrieved);
            assertEquals(1, storage.getCachedEntityDataCount());
        }

        @Test
        @DisplayName("Should handle null entity data")
        void shouldHandleNullEntityData() {
            long entityId = 12345L;

            storage.cacheEntityData(entityId, null);

            assertNull(storage.getEntityData(entityId));
            assertEquals(0, storage.getCachedEntityDataCount()); // Null data should not be cached
        }

        @Test
        @DisplayName("Should overwrite existing entity data")
        void shouldOverwriteExistingEntityData() {
            long entityId = 12345L;
            byte[] originalData = {1, 2, 3};
            byte[] newData = {4, 5, 6, 7};

            storage.cacheEntityData(entityId, originalData);
            storage.cacheEntityData(entityId, newData);

            byte[] retrieved = storage.getEntityData(entityId);
            assertArrayEquals(newData, retrieved);
            assertEquals(1, storage.getCachedEntityDataCount()); // Should still be 1
        }

        @Test
        @DisplayName("Should clear all entity data")
        void shouldClearAllEntityData() {
            storage.cacheEntityData(1L, new byte[]{1});
            storage.cacheEntityData(2L, new byte[]{2});

            assertEquals(2, storage.getCachedEntityDataCount());

            storage.clearEntityData();

            assertEquals(0, storage.getCachedEntityDataCount());
            assertNull(storage.getEntityData(1L));
            assertNull(storage.getEntityData(2L));
        }
    }

    @Nested
    @DisplayName("Schematic Cache Tests")
    class SchematicCacheTests {

        @Test
        @DisplayName("Should cache and retrieve schematics")
        void shouldCacheAndRetrieveSchematics() {
            String name = "test_schematic";
            byte[] data = "schematic_data".getBytes();

            storage.cacheSchematic(name, data);

            byte[] retrieved = storage.getSchematic(name);
            assertArrayEquals(data, retrieved);
            assertEquals(1, storage.getCachedSchematicCount());
        }

        @Test
        @DisplayName("Should remove specific schematics")
        void shouldRemoveSpecificSchematics() {
            String name1 = "schematic1";
            String name2 = "schematic2";
            byte[] data = "data".getBytes();

            storage.cacheSchematic(name1, data);
            storage.cacheSchematic(name2, data);

            assertEquals(2, storage.getCachedSchematicCount());

            storage.removeSchematic(name1);

            assertEquals(1, storage.getCachedSchematicCount());
            assertNull(storage.getSchematic(name1));
            assertNotNull(storage.getSchematic(name2));
        }

        @Test
        @DisplayName("Should clear all schematics")
        void shouldClearAllSchematics() {
            storage.cacheSchematic("schematic1", "data1".getBytes());
            storage.cacheSchematic("schematic2", "data2".getBytes());

            assertEquals(2, storage.getCachedSchematicCount());

            storage.clearSchematics();

            assertEquals(0, storage.getCachedSchematicCount());
            assertNull(storage.getSchematic("schematic1"));
            assertNull(storage.getSchematic("schematic2"));
        }
    }

    @Nested
    @DisplayName("Permission Check Tests")
    class PermissionCheckTests {

        @BeforeEach
        void setUpPermissions() {
            storage.setServuxDetected(true);
            storage.setSupportedFeatures(
                ServuxProtocolStorage.FEATURE_SCHEMATIC_OPERATIONS |
                ServuxProtocolStorage.FEATURE_ENTITY_DATA_SYNC |
                ServuxProtocolStorage.FEATURE_ACCURATE_PLACEMENT
            );
            storage.setPermissions(
                ServuxProtocolStorage.PERMISSION_UPLOAD_SCHEMATICS |
                ServuxProtocolStorage.PERMISSION_ENTITY_DATA |
                ServuxProtocolStorage.PERMISSION_ACCURATE_PLACEMENT
            );
        }

        @Test
        @DisplayName("Should check schematic upload capability")
        void shouldCheckSchematicUploadCapability() {
            assertTrue(storage.canUploadSchematics());
        }

        @Test
        @DisplayName("Should check schematic download capability")
        void shouldCheckSchematicDownloadCapability() {
            // Not permitted for download
            assertFalse(storage.canDownloadSchematics());

            // Add download permission
            storage.setPermissions(storage.getPermissions() | ServuxProtocolStorage.PERMISSION_DOWNLOAD_SCHEMATICS);
            assertTrue(storage.canDownloadSchematics());
        }

        @Test
        @DisplayName("Should check entity data sync capability")
        void shouldCheckEntityDataSyncCapability() {
            assertTrue(storage.canSyncEntityData());
        }

        @Test
        @DisplayName("Should check accurate placement capability")
        void shouldCheckAccuratePlacementCapability() {
            assertTrue(storage.canUseAccuratePlacement());
        }

        @Test
        @DisplayName("Should require both feature and permission")
        void shouldRequireBothFeatureAndPermission() {
            // Remove feature support
            storage.setSupportedFeatures(0);
            assertFalse(storage.canUploadSchematics());
            assertFalse(storage.canSyncEntityData());
            assertFalse(storage.canUseAccuratePlacement());

            // Restore features, remove permissions
            storage.setSupportedFeatures(
                ServuxProtocolStorage.FEATURE_SCHEMATIC_OPERATIONS |
                ServuxProtocolStorage.FEATURE_ENTITY_DATA_SYNC |
                ServuxProtocolStorage.FEATURE_ACCURATE_PLACEMENT
            );
            storage.setPermissions(0);

            assertFalse(storage.canUploadSchematics());
            assertFalse(storage.canSyncEntityData());
            assertFalse(storage.canUseAccuratePlacement());
        }
    }

    @Nested
    @DisplayName("Thread Safety Tests")
    class ThreadSafetyTests {

        @Test
        @DisplayName("Should handle concurrent cache operations safely")
        void shouldHandleConcurrentCacheOperationsSafely() throws InterruptedException {
            final int threadCount = 10;
            final int operationsPerThread = 100;
            Thread[] threads = new Thread[threadCount];

            for (int i = 0; i < threadCount; i++) {
                final int threadId = i;
                threads[i] = new Thread(() -> {
                    for (int j = 0; j < operationsPerThread; j++) {
                        long entityId = threadId * 1000L + j;
                        String schematicName = "thread" + threadId + "_schematic" + j;
                        byte[] data = ("data_" + threadId + "_" + j).getBytes();

                        storage.cacheEntityData(entityId, data);
                        storage.cacheSchematic(schematicName, data);

                        // Verify data can be retrieved
                        assertNotNull(storage.getEntityData(entityId));
                        assertNotNull(storage.getSchematic(schematicName));
                    }
                });
            }

            // Start all threads
            for (Thread thread : threads) {
                thread.start();
            }

            // Wait for completion
            for (Thread thread : threads) {
                thread.join(10000); // 10 second timeout
            }

            // Verify final counts
            assertEquals(threadCount * operationsPerThread, storage.getCachedEntityDataCount());
            assertEquals(threadCount * operationsPerThread, storage.getCachedSchematicCount());
        }

        @Test
        @DisplayName("Should handle concurrent transaction operations safely")
        void shouldHandleConcurrentTransactionOperationsSafely() throws InterruptedException {
            final int threadCount = 5;
            final int transactionsPerThread = 50;
            Thread[] threads = new Thread[threadCount];

            for (int i = 0; i < threadCount; i++) {
                threads[i] = new Thread(() -> {
                    for (int j = 0; j < transactionsPerThread; j++) {
                        int transactionId = storage.getNextTransactionId();
                        storage.startTransaction(transactionId);
                        assertTrue(storage.isTransactionActive(transactionId));
                        storage.completeTransaction(transactionId);
                        assertFalse(storage.isTransactionActive(transactionId));
                    }
                });
            }

            // Start all threads
            for (Thread thread : threads) {
                thread.start();
            }

            // Wait for completion
            for (Thread thread : threads) {
                thread.join(5000); // 5 second timeout
            }

            // All transactions should be completed
            // Transaction IDs should be unique and sequential
            int finalTransactionId = storage.getNextTransactionId();
            assertEquals(threadCount * transactionsPerThread + 1, finalTransactionId);
        }
    }
}