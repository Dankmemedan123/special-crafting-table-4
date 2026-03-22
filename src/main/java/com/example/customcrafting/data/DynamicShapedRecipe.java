package com.example.customcrafting.data;

import com.example.customcrafting.CustomCraftingMod;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/**
 * A CraftingRecipe implementation that wraps our saved CustomRecipe data.
 *
 * When injected into the RecipeManager under RecipeType.CRAFTING, vanilla
 * crafting tables (and any mod that queries CRAFTING recipes) will see it.
 *
 * This is a shaped recipe: position matters. The 3x3 grid must match exactly.
 * Matching logic uses ItemStack.isSameItemSameTags() (ignoring count),
 * consistent with how our CustomRecipe.matches() works.
 */
public class DynamicShapedRecipe implements CraftingRecipe {
    private final ResourceLocation id;
    private final CustomRecipe source;
    private final NonNullList<Ingredient> ingredients;

    public DynamicShapedRecipe(ResourceLocation id, CustomRecipe source) {
        this.id = id;
        this.source = source;

        // Build Ingredient list for getIngredients() / JEI compatibility
        this.ingredients = NonNullList.withSize(9, Ingredient.EMPTY);
        for (int i = 0; i < 9; i++) {
            ItemStack ing = source.ingredients[i];
            if (!ing.isEmpty()) {
                this.ingredients.set(i, Ingredient.of(ing));
            }
        }
    }

    /**
     * Does the crafting grid match this recipe?
     * Position-sensitive: slot i must match ingredient i.
     * Uses isSameItemSameTags (item type + NBT, ignoring count).
     */
    @Override
    public boolean matches(CraftingContainer container, Level level) {
        // Our recipes are always 3x3 — canCraftInDimensions guards this too,
        // but be defensive here as well
        if (container.getWidth() < 3 || container.getHeight() < 3) {
            return false;
        }
        // Try all possible positions in the grid (for grids larger than 3x3)
        for (int xOff = 0; xOff <= container.getWidth() - 3; xOff++) {
            for (int yOff = 0; yOff <= container.getHeight() - 3; yOff++) {
                if (matchesAt(container, xOff, yOff)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean matchesAt(CraftingContainer container, int xOff, int yOff) {
        for (int row = 0; row < container.getHeight(); row++) {
            for (int col = 0; col < container.getWidth(); col++) {
                ItemStack actual = container.getItem(col + row * container.getWidth());

                // Determine what this position should have
                int recipeCol = col - xOff;
                int recipeRow = row - yOff;
                ItemStack required;
                if (recipeCol >= 0 && recipeCol < 3 && recipeRow >= 0 && recipeRow < 3) {
                    required = source.ingredients[recipeCol + recipeRow * 3];
                } else {
                    required = ItemStack.EMPTY;
                }

                // Compare: item type + NBT + sufficient count
                if (required.isEmpty() && actual.isEmpty()) continue;
                if (required.isEmpty() != actual.isEmpty()) return false;
                if (!ItemStack.isSameItemSameTags(required, actual)) return false;
                if (actual.getCount() < required.getCount()) return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        return source.output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return source.output.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.DYNAMIC_SHAPED.get();
    }

    @Override
    public RecipeType<?> getType() {
        // Register under CRAFTING so vanilla crafting tables see it
        return RecipeType.CRAFTING;
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
    }

    /** Get the underlying CustomRecipe for reference. */
    public CustomRecipe getSource() {
        return source;
    }
}
