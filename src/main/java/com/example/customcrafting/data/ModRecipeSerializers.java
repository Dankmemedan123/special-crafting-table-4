package com.example.customcrafting.data;

import com.example.customcrafting.CustomCraftingMod;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import javax.annotation.Nullable;

/**
 * Registers our custom RecipeSerializer for DynamicShapedRecipe.
 *
 * The serializer is required by the Recipe interface. Since our recipes are
 * created at runtime from NBT (not from JSON datapacks), the fromJson method
 * returns null (no-op). But toNetwork/fromNetwork must work so the client
 * receives synced recipes for the recipe book.
 */
public class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, CustomCraftingMod.MOD_ID);

    public static final RegistryObject<RecipeSerializer<DynamicShapedRecipe>> DYNAMIC_SHAPED =
            SERIALIZERS.register("dynamic_shaped", DynamicShapedSerializer::new);

    public static class DynamicShapedSerializer implements RecipeSerializer<DynamicShapedRecipe> {

        /**
         * Not used — our recipes come from NBT at runtime, not from JSON datapacks.
         * Returns null; the RecipeManager will skip null results.
         */
        @Override
        public DynamicShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
            // We never load from JSON — recipes are injected at runtime
            // Return a dummy that won't match anything
            return null;
        }

        /**
         * Decode from network — client receives this during recipe sync.
         */
        @Override
        @Nullable
        public DynamicShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ItemStack[] ingredients = new ItemStack[9];
            for (int i = 0; i < 9; i++) {
                ingredients[i] = buf.readItem();
            }
            ItemStack output = buf.readItem();
            CustomRecipe source = new CustomRecipe(ingredients, output);
            return new DynamicShapedRecipe(id, source);
        }

        /**
         * Encode to network — server sends this during recipe sync.
         */
        @Override
        public void toNetwork(FriendlyByteBuf buf, DynamicShapedRecipe recipe) {
            CustomRecipe source = recipe.getSource();
            for (int i = 0; i < 9; i++) {
                buf.writeItem(source.ingredients[i]);
            }
            buf.writeItem(source.output);
        }
    }
}
