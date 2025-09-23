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
import com.viaversion.viaversion.libs.fastutil.ints.Int2ObjectMap;
import com.viaversion.viaversion.libs.fastutil.ints.Int2ObjectOpenHashMap;
import com.viaversion.viaversion.libs.fastutil.objects.Object2IntMap;
import com.viaversion.viaversion.libs.fastutil.objects.Object2IntOpenHashMap;

import java.util.Collection;
import java.util.Collections;

public class RecipeStorage implements StorableObject {

    private final Int2ObjectMap<String> bedrockToJavaRecipes = new Int2ObjectOpenHashMap<>();
    private final Object2IntMap<String> javaToBedrockRecipes = new Object2IntOpenHashMap<>();

    public RecipeStorage() {
        this.javaToBedrockRecipes.defaultReturnValue(-1);
    }

    public void storeRecipe(final int bedrockNetworkId, final String javaRecipeId) {
        if (javaRecipeId == null || javaRecipeId.isEmpty()) {
            return;
        }

        // Remove old mapping if Java recipe ID was already mapped to a different Bedrock ID
        int oldBedrockId = this.javaToBedrockRecipes.getInt(javaRecipeId);
        if (oldBedrockId != -1 && oldBedrockId != bedrockNetworkId) {
            this.bedrockToJavaRecipes.remove(oldBedrockId);
        }

        this.bedrockToJavaRecipes.put(bedrockNetworkId, javaRecipeId);
        this.javaToBedrockRecipes.put(javaRecipeId, bedrockNetworkId);
    }

    public String getJavaRecipe(final int bedrockNetworkId) {
        return this.bedrockToJavaRecipes.get(bedrockNetworkId);
    }

    public int getBedrockRecipe(final String javaRecipeId) {
        return this.javaToBedrockRecipes.getInt(javaRecipeId);
    }

    public boolean hasJavaRecipe(final int bedrockNetworkId) {
        return this.bedrockToJavaRecipes.containsKey(bedrockNetworkId);
    }

    public boolean hasBedrockRecipe(final String javaRecipeId) {
        return this.javaToBedrockRecipes.containsKey(javaRecipeId);
    }

    public void removeRecipe(final int bedrockNetworkId) {
        final String javaRecipeId = this.bedrockToJavaRecipes.remove(bedrockNetworkId);
        if (javaRecipeId != null) {
            this.javaToBedrockRecipes.removeInt(javaRecipeId);
        }
    }

    public void removeRecipe(final String javaRecipeId) {
        final int bedrockNetworkId = this.javaToBedrockRecipes.removeInt(javaRecipeId);
        if (bedrockNetworkId != -1) {
            this.bedrockToJavaRecipes.remove(bedrockNetworkId);
        }
    }

    public void clearRecipes() {
        this.bedrockToJavaRecipes.clear();
        this.javaToBedrockRecipes.clear();
    }

    public Collection<String> getJavaRecipes() {
        return Collections.unmodifiableCollection(this.bedrockToJavaRecipes.values());
    }

    public int getRecipeCount() {
        return this.bedrockToJavaRecipes.size();
    }

}