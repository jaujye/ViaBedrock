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

import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.InventorySourceType;

public class InventorySource {

    private final InventorySourceType type;
    private final byte containerId;
    private final int slot;
    private final int flags;

    public InventorySource(InventorySourceType type, byte containerId, int slot, int flags) {
        this.type = type;
        this.containerId = containerId;
        this.slot = slot;
        this.flags = flags;
    }

    public InventorySourceType getType() {
        return type;
    }

    public byte getContainerId() {
        return containerId;
    }

    public int getSlot() {
        return slot;
    }

    public int getFlags() {
        return flags;
    }

    @Override
    public String toString() {
        return "InventorySource{" +
                "type=" + type +
                ", containerId=" + containerId +
                ", slot=" + slot +
                ", flags=" + flags +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InventorySource that = (InventorySource) o;
        return containerId == that.containerId &&
               slot == that.slot &&
               flags == that.flags &&
               type == that.type;
    }

    @Override
    public int hashCode() {
        int result = type.hashCode();
        result = 31 * result + (int) containerId;
        result = 31 * result + slot;
        result = 31 * result + flags;
        return result;
    }
}