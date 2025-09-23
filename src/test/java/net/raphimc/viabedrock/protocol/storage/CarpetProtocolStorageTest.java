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
import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for CarpetProtocolStorage
 * Phase 3: Quality Assurance & Testing
 */
public class CarpetProtocolStorageTest {

    private CarpetProtocolStorage storage;

    @BeforeEach
    void setUp() {
        storage = new CarpetProtocolStorage();
    }

    @Nested
    @DisplayName("Protocol Detection Tests")
    class ProtocolDetectionTests {

        @Test
        @DisplayName("Should initialize with carpet not detected")
        void shouldInitializeWithCarpetNotDetected() {
            assertFalse(storage.isCarpetDetected());
            assertEquals(0, storage.getProtocolVersion());
            assertFalse(storage.isAccuratePlacementSupported());
            assertFalse(storage.isEasyPlaceToggleSupported());
        }

        @Test
        @DisplayName("Should detect Carpet protocol version 2")
        void shouldDetectCarpetProtocolVersion2() {
            byte[] data = {2}; // Protocol version 2

            storage.handleCarpetHello(data);

            assertTrue(storage.isCarpetDetected());
            assertEquals(2, storage.getProtocolVersion());
            assertTrue(storage.isAccuratePlacementSupported());
            assertFalse(storage.isEasyPlaceToggleSupported());
        }

        @Test
        @DisplayName("Should detect Carpet protocol version 3")
        void shouldDetectCarpetProtocolVersion3() {
            byte[] data = {3}; // Protocol version 3

            storage.handleCarpetHello(data);

            assertTrue(storage.isCarpetDetected());
            assertEquals(3, storage.getProtocolVersion());
            assertTrue(storage.isAccuratePlacementSupported());
            assertTrue(storage.isEasyPlaceToggleSupported());
        }

        @Test
        @DisplayName("Should handle empty data gracefully")
        void shouldHandleEmptyDataGracefully() {
            byte[] emptyData = {};

            storage.handleCarpetHello(emptyData);

            assertFalse(storage.isCarpetDetected());
            assertEquals(0, storage.getProtocolVersion());
            assertFalse(storage.isAccuratePlacementSupported());
            assertFalse(storage.isEasyPlaceToggleSupported());
        }

        @Test
        @DisplayName("Should handle null data gracefully")
        void shouldHandleNullDataGracefully() {
            assertDoesNotThrow(() -> storage.handleCarpetHello(null));

            assertFalse(storage.isCarpetDetected());
            assertEquals(0, storage.getProtocolVersion());
        }

        @Test
        @DisplayName("Should handle large protocol version numbers")
        void shouldHandleLargeProtocolVersionNumbers() {
            byte[] data = {(byte) 255}; // Large version number

            storage.handleCarpetHello(data);

            assertTrue(storage.isCarpetDetected());
            assertEquals(255, storage.getProtocolVersion());
            assertTrue(storage.isAccuratePlacementSupported()); // >= 2
            assertTrue(storage.isEasyPlaceToggleSupported()); // >= 3
        }
    }

    @Nested
    @DisplayName("Feature Support Tests")
    class FeatureSupportTests {

        @Test
        @DisplayName("Should support accurate placement for version 2 and above")
        void shouldSupportAccuratePlacementForVersion2AndAbove() {
            // Test version 1 - no support
            storage.handleCarpetHello(new byte[]{1});
            assertFalse(storage.isAccuratePlacementSupported());

            // Test version 2 - support starts
            storage.handleCarpetHello(new byte[]{2});
            assertTrue(storage.isAccuratePlacementSupported());

            // Test version 3 - still supported
            storage.handleCarpetHello(new byte[]{3});
            assertTrue(storage.isAccuratePlacementSupported());
        }

        @Test
        @DisplayName("Should support easy place toggle for version 3 and above")
        void shouldSupportEasyPlaceToggleForVersion3AndAbove() {
            // Test version 2 - no support
            storage.handleCarpetHello(new byte[]{2});
            assertFalse(storage.isEasyPlaceToggleSupported());

            // Test version 3 - support starts
            storage.handleCarpetHello(new byte[]{3});
            assertTrue(storage.isEasyPlaceToggleSupported());

            // Test version 4 - still supported
            storage.handleCarpetHello(new byte[]{4});
            assertTrue(storage.isEasyPlaceToggleSupported());
        }
    }

    @Nested
    @DisplayName("Edge Cases and Error Handling")
    class EdgeCasesAndErrorHandling {

        @Test
        @DisplayName("Should handle protocol version overwrite")
        void shouldHandleProtocolVersionOverwrite() {
            // First detection
            storage.handleCarpetHello(new byte[]{2});
            assertEquals(2, storage.getProtocolVersion());
            assertTrue(storage.isAccuratePlacementSupported());
            assertFalse(storage.isEasyPlaceToggleSupported());

            // Second detection with higher version
            storage.handleCarpetHello(new byte[]{3});
            assertEquals(3, storage.getProtocolVersion());
            assertTrue(storage.isAccuratePlacementSupported());
            assertTrue(storage.isEasyPlaceToggleSupported());
        }

        @Test
        @DisplayName("Should handle protocol version downgrade")
        void shouldHandleProtocolVersionDowngrade() {
            // First detection with higher version
            storage.handleCarpetHello(new byte[]{3});
            assertEquals(3, storage.getProtocolVersion());
            assertTrue(storage.isEasyPlaceToggleSupported());

            // Second detection with lower version
            storage.handleCarpetHello(new byte[]{2});
            assertEquals(2, storage.getProtocolVersion());
            assertFalse(storage.isEasyPlaceToggleSupported());
        }

        @Test
        @DisplayName("Should handle negative protocol version")
        void shouldHandleNegativeProtocolVersion() {
            byte[] data = {(byte) -1}; // Negative value

            storage.handleCarpetHello(data);

            assertTrue(storage.isCarpetDetected());
            assertEquals(255, storage.getProtocolVersion()); // Should be treated as unsigned
        }

        @Test
        @DisplayName("Should be thread-safe for concurrent access")
        void shouldBeThreadSafeForConcurrentAccess() {
            final int threadCount = 10;
            final int iterationsPerThread = 100;
            Thread[] threads = new Thread[threadCount];

            for (int i = 0; i < threadCount; i++) {
                final int version = (i % 3) + 1; // Versions 1, 2, 3
                threads[i] = new Thread(() -> {
                    for (int j = 0; j < iterationsPerThread; j++) {
                        storage.handleCarpetHello(new byte[]{(byte) version});
                        // Verify state consistency
                        assertTrue(storage.isCarpetDetected());
                        assertTrue(storage.getProtocolVersion() >= 1);
                    }
                });
            }

            // Start all threads
            for (Thread thread : threads) {
                thread.start();
            }

            // Wait for completion
            assertDoesNotThrow(() -> {
                for (Thread thread : threads) {
                    thread.join(5000); // 5 second timeout
                }
            });

            // Verify final state is valid
            assertTrue(storage.isCarpetDetected());
            assertTrue(storage.getProtocolVersion() >= 1 && storage.getProtocolVersion() <= 3);
        }
    }

    @Nested
    @DisplayName("Performance Tests")
    class PerformanceTests {

        @Test
        @DisplayName("Should handle rapid protocol detection efficiently")
        void shouldHandleRapidProtocolDetectionEfficiently() {
            final int iterations = 10000;
            byte[] data = {3};

            long startTime = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                storage.handleCarpetHello(data);
            }
            long endTime = System.nanoTime();

            long duration = endTime - startTime;
            long avgTimePerCall = duration / iterations;

            // Should complete in reasonable time (< 1 microsecond per call)
            assertTrue(avgTimePerCall < 1000,
                "Average time per call was " + avgTimePerCall + " nanoseconds, expected < 1000");

            // Verify state is still correct
            assertTrue(storage.isCarpetDetected());
            assertEquals(3, storage.getProtocolVersion());
        }
    }
}