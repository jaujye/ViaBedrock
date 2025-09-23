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

import com.viaversion.viaversion.api.connection.StorableObject;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServuxProtocolStorage implements StorableObject {

    // Servux V3 feature flags
    public static final int FEATURE_ENTITY_DATA_SYNC = 1 << 0;
    public static final int FEATURE_SCHEMATIC_OPERATIONS = 1 << 1;
    public static final int FEATURE_ACCURATE_PLACEMENT = 1 << 2;
    public static final int FEATURE_PERMISSION_SYSTEM = 1 << 3;

    // Permission flags
    public static final int PERMISSION_UPLOAD_SCHEMATICS = 1 << 0;
    public static final int PERMISSION_DOWNLOAD_SCHEMATICS = 1 << 1;
    public static final int PERMISSION_ENTITY_DATA = 1 << 2;
    public static final int PERMISSION_ACCURATE_PLACEMENT = 1 << 3;

    private boolean servuxDetected = false;
    private int protocolVersion = 0;
    private int supportedFeatures = 0;
    private int permissions = 0;

    private final AtomicInteger transactionIdCounter = new AtomicInteger(1);
    private final Map<Integer, Long> activeTransactions = new ConcurrentHashMap<>();
    private final Map<Long, byte[]> entityDataCache = new ConcurrentHashMap<>();
    private final Map<String, byte[]> schematicCache = new ConcurrentHashMap<>();

    public boolean isServuxDetected() {
        return servuxDetected;
    }

    public void setServuxDetected(boolean servuxDetected) {
        this.servuxDetected = servuxDetected;
    }

    public int getProtocolVersion() {
        return protocolVersion;
    }

    public void setProtocolVersion(int protocolVersion) {
        this.protocolVersion = protocolVersion;
    }

    public int getSupportedFeatures() {
        return supportedFeatures;
    }

    public void setSupportedFeatures(int supportedFeatures) {
        this.supportedFeatures = supportedFeatures;
    }

    public boolean supportsFeature(int feature) {
        return servuxDetected && (supportedFeatures & feature) != 0;
    }

    public int getPermissions() {
        return permissions;
    }

    public void setPermissions(int permissions) {
        this.permissions = permissions;
    }

    public boolean hasPermission(int permission) {
        return (permissions & permission) != 0;
    }

    public int getNextTransactionId() {
        return transactionIdCounter.getAndIncrement();
    }

    public void startTransaction(int transactionId) {
        activeTransactions.put(transactionId, System.currentTimeMillis());
    }

    public void completeTransaction(int transactionId) {
        activeTransactions.remove(transactionId);
    }

    public boolean isTransactionActive(int transactionId) {
        return activeTransactions.containsKey(transactionId);
    }

    public void cacheEntityData(long entityId, byte[] nbtData) {
        if (nbtData != null) {
            entityDataCache.put(entityId, nbtData);
        }
    }

    public byte[] getEntityData(long entityId) {
        return entityDataCache.get(entityId);
    }

    public void clearEntityData() {
        entityDataCache.clear();
    }

    public void cacheSchematic(String name, byte[] data) {
        if (name != null && data != null) {
            schematicCache.put(name, data);
        }
    }

    public byte[] getSchematic(String name) {
        return schematicCache.get(name);
    }

    public void removeSchematic(String name) {
        schematicCache.remove(name);
    }

    public void clearSchematics() {
        schematicCache.clear();
    }

    public int getCachedSchematicCount() {
        return schematicCache.size();
    }

    public int getCachedEntityDataCount() {
        return entityDataCache.size();
    }

    public void cleanupExpiredTransactions(long timeoutMs) {
        final long now = System.currentTimeMillis();
        activeTransactions.entrySet().removeIf(entry ->
            now - entry.getValue() > timeoutMs);
    }

    public boolean canUploadSchematics() {
        return supportsFeature(FEATURE_SCHEMATIC_OPERATIONS) &&
               hasPermission(PERMISSION_UPLOAD_SCHEMATICS);
    }

    public boolean canDownloadSchematics() {
        return supportsFeature(FEATURE_SCHEMATIC_OPERATIONS) &&
               hasPermission(PERMISSION_DOWNLOAD_SCHEMATICS);
    }

    public boolean canSyncEntityData() {
        return supportsFeature(FEATURE_ENTITY_DATA_SYNC) &&
               hasPermission(PERMISSION_ENTITY_DATA);
    }

    public boolean canUseAccuratePlacement() {
        return supportsFeature(FEATURE_ACCURATE_PLACEMENT) &&
               hasPermission(PERMISSION_ACCURATE_PLACEMENT);
    }

}