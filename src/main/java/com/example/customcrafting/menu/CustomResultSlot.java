package com.example.customcrafting.menu;

import com.example.customcrafting.data.CustomRecipe;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Output slot for the Custom Crafting Table.
 *
 * When a matched recipe exists and the player takes the output:
 *   1. Each ingredient slot (0-8) is shrunk by the RECIPE's required count
 *      (e.g., if the recipe needs 2 diamonds in slot 0, shrink by 2, not 1)
 *   2. The menu's match state is cleared so the next tick re-evaluates
 */
public class CustomResultSlot extends Slot {
    private final Container craftingGrid;
    private final CustomCraftingTableMenu parentMenu;

    public CustomResultSlot(Container resultContainer, int slotIndex, int x, int y,
                            Container craftingGrid, CustomCraftingTableMenu parentMenu) {
        super(resultContainer, slotIndex, x, y);
        this.craftingGrid = craftingGrid;
        this.parentMenu = parentMenu;
    }

    // Allow placement so players can still manually define output for saving recipes
    @Override
    public boolean mayPlace(ItemStack stack) { return true; }

    @Override
    public boolean mayPickup(Player player) { return true; }

    @Override
    public void onTake(Player player, ItemStack stack) {
        if (parentMenu.hasActiveRecipeMatch()) {
            CustomRecipe recipe = parentMenu.getMatchedRecipe();

            for (int i = 0; i < 9; i++) {
                ItemStack gridItem = craftingGrid.getItem(i);
                if (!gridItem.isEmpty()) {
                    // Shrink by the recipe's required count for this slot
                    // If no matched recipe stored, fall back to shrink by 1
                    int shrinkAmount = 1;
                    if (recipe != null && !recipe.ingredients[i].isEmpty()) {
                        shrinkAmount = recipe.ingredients[i].getCount();
                    }

                    gridItem.shrink(shrinkAmount);
                    if (gridItem.isEmpty()) {
                        craftingGrid.setItem(i, ItemStack.EMPTY);
                    }
                }
            }

            // Clear match state — the next containerTick will re-evaluate
            parentMenu.clearActiveRecipeMatch();
            parentMenu.setMatchedRecipe(null);
        }
        super.onTake(player, stack);
    }
}
