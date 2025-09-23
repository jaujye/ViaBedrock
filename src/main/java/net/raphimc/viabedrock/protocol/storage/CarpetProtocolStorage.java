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

public class CarpetProtocolStorage implements StorableObject {

    private boolean carpetDetected = false;
    private int protocolVersion = 0;
    private boolean accuratePlacementSupported = false;
    private boolean easyPlaceToggleSupported = false;

    public void handleCarpetHello(final byte[] data) {
        if (data != null && data.length >= 1) {
            this.carpetDetected = true;
            this.protocolVersion = data[0] & 0xFF;
            this.accuratePlacementSupported = this.protocolVersion >= 2;
            this.easyPlaceToggleSupported = this.protocolVersion >= 3;
        }
    }

    public boolean isCarpetDetected() {
        return this.carpetDetected;
    }

    public int getProtocolVersion() {
        return this.protocolVersion;
    }

    public boolean isAccuratePlacementSupported() {
        return this.accuratePlacementSupported;
    }

    public boolean isEasyPlaceToggleSupported() {
        return this.easyPlaceToggleSupported;
    }

    public boolean supportsVersion(final int version) {
        return this.carpetDetected && this.protocolVersion >= version;
    }

}