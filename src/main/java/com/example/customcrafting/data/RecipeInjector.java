package com.example.customcrafting.data;

import com.example.customcrafting.CustomCraftingMod;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.util.*;

/**
 * Injects saved custom recipes into Minecraft's RecipeManager so they
 * appear in ALL crafting stations (vanilla crafting table, player 2x2 grid,
 * any modded station that queries RecipeType.CRAFTING).
 *
 * How it works:
 *   1. RecipeManager stores recipes in two internal maps:
 *      - recipes: Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>>
 *      - byName:  Map<ResourceLocation, Recipe<?>>
 *   2. After datapack loading, these maps are ImmutableMap instances
 *   3. We replace them with mutable HashMap copies, add our recipes, then set back
 *   4. Each injected recipe gets a unique ResourceLocation: customcrafting:dynamic_N
 *
 * Called by:
 *   - ServerStartedEvent (initial injection after world load)
 *   - SaveRecipePacket.handle() (after saving a new recipe)
 *   - CustomCraftingCommand remove/clear (after deletion)
 *   - AddReloadListenerEvent callback (after /reload)
 */
public class RecipeInjector {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String RECIPE_PREFIX = "dynamic_";

    // Field references (resolved once, cached)
    private static Field recipesField;
    private static Field byNameField;
    private static boolean fieldsResolved = false;

    /**
     * Inject all saved custom recipes into the RecipeManager.
     * Safe to call multiple times — clears previous injections first.
     */
    @SuppressWarnings("unchecked")
    public static void injectAll(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        CustomRecipeData data = CustomRecipeData.getOrCreate(server);
        List<CustomRecipe> recipes = data.getRecipes();

        try {
            resolveFields();

            // Get current maps
            Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipesMap =
                    (Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>>) recipesField.get(manager);
            Map<ResourceLocation, Recipe<?>> byNameMap =
                    (Map<ResourceLocation, Recipe<?>>) byNameField.get(manager);

            // Create mutable copies (originals are likely ImmutableMap)
            Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> mutableRecipes = new HashMap<>(recipesMap);
            Map<ResourceLocation, Recipe<?>> mutableByName = new HashMap<>(byNameMap);

            // Get or create the crafting recipe sub-map
            Map<ResourceLocation, Recipe<?>> craftingMap = new HashMap<>(
                    mutableRecipes.getOrDefault(RecipeType.CRAFTING, Collections.emptyMap()));

            // Remove any previously injected dynamic recipes (clean slate)
            craftingMap.entrySet().removeIf(e ->
                    e.getKey().getNamespace().equals(CustomCraftingMod.MOD_ID)
                    && e.getKey().getPath().startsWith(RECIPE_PREFIX));
            mutableByName.entrySet().removeIf(e ->
                    e.getKey().getNamespace().equals(CustomCraftingMod.MOD_ID)
                    && e.getKey().getPath().startsWith(RECIPE_PREFIX));

            // Inject each saved recipe into vanilla's RecipeManager.
            // IMPORTANT: Only inject recipes where ALL ingredients have count <= 1.
            // Vanilla crafting tables hardcode removeItem(i, 1) — they always consume
            // exactly 1 per slot. Multi-count recipes (e.g., 2 diamonds) would lose
            // items incorrectly in vanilla tables. Those recipes still work correctly
            // in our Custom Crafting Table which has count-aware consumption.
            int injected = 0;
            int skippedMultiCount = 0;
            for (int i = 0; i < recipes.size(); i++) {
                CustomRecipe customRecipe = recipes.get(i);

                // Check if any ingredient requires count > 1
                boolean hasMultiCount = false;
                for (ItemStack ing : customRecipe.ingredients) {
                    if (!ing.isEmpty() && ing.getCount() > 1) {
                        hasMultiCount = true;
                        break;
                    }
                }

                if (hasMultiCount) {
                    skippedMultiCount++;
                    continue; // Only works in our custom table
                }

                ResourceLocation id = new ResourceLocation(
                        CustomCraftingMod.MOD_ID, RECIPE_PREFIX + i);
                DynamicShapedRecipe dynamic = new DynamicShapedRecipe(id, customRecipe);

                craftingMap.put(id, dynamic);
                mutableByName.put(id, dynamic);
                injected++;
            }

            // Write back
            mutableRecipes.put(RecipeType.CRAFTING, craftingMap);
            recipesField.set(manager, mutableRecipes);
            byNameField.set(manager, mutableByName);

            LOGGER.info("[CustomCrafting] Injected {} recipe(s) into RecipeManager ({} multi-count recipes only available in Custom Crafting Table)",
                    injected, skippedMultiCount);

            // Resync recipes to all connected players so their recipe books update
            resyncToAllPlayers(server);

        } catch (Exception e) {
            LOGGER.error("[CustomCrafting] Failed to inject recipes into RecipeManager", e);
        }
    }

    /**
     * Resolve the private fields on RecipeManager via reflection.
     * Tries official mapping names first, then SRG names as fallback.
     */
    private static void resolveFields() throws NoSuchFieldException {
        if (fieldsResolved) return;

        Class<RecipeManager> clazz = RecipeManager.class;

        // In dev (official mappings): "recipes" and "byName"
        // In production (SRG mappings): "f_44007_" and "f_199900_"
        recipesField = findField(clazz, "recipes", "f_44007_");
        byNameField = findField(clazz, "byName", "f_199900_");

        recipesField.setAccessible(true);
        byNameField.setAccessible(true);
        fieldsResolved = true;
    }

    /**
     * Try to find a field by multiple names (official, then SRG).
     */
    private static Field findField(Class<?> clazz, String... names) throws NoSuchFieldException {
        for (String name : names) {
            try {
                return clazz.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {}
        }
        // Last resort: search all fields for matching type signature
        for (Field f : clazz.getDeclaredFields()) {
            if (f.getType() == Map.class) {
                // Heuristic: first Map field is 'recipes', second is 'byName'
                // This is fragile but works as a final fallback
                LOGGER.warn("[CustomCrafting] Using fallback field resolution: {}", f.getName());
                return f;
            }
        }
        throw new NoSuchFieldException("Could not find recipe map field in RecipeManager. " +
                "Tried: " + String.join(", ", names));
    }

    /**
     * Send updated recipe list to all connected players.
     * Without this, clients won't see injected recipes until they relog.
     *
     * Uses the same packet vanilla sends during /reload:
     * ClientboundUpdateRecipesPacket, which contains the full recipe list.
     */
    private static void resyncToAllPlayers(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();

        // Build the packet from current RecipeManager state (now includes our injected recipes)
        ClientboundUpdateRecipesPacket packet = new ClientboundUpdateRecipesPacket(manager.getRecipes());

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(packet);
        }
        LOGGER.debug("[CustomCrafting] Resynced recipes to {} player(s)",
                server.getPlayerList().getPlayers().size());
    }
}
