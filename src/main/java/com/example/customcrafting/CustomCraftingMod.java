package com.example.customcrafting;

import com.example.customcrafting.command.CustomCraftingCommand;
import com.example.customcrafting.data.ModRecipeSerializers;
import com.example.customcrafting.data.RecipeInjector;
import com.example.customcrafting.network.NetworkHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CustomCraftingMod.MOD_ID)
public class CustomCraftingMod {
    public static final String MOD_ID = "customcrafting";

    public CustomCraftingMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Registry registrations — all on mod event bus (lesson 9.7)
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        ModRecipeSerializers.SERIALIZERS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CustomCraftingCommand.register(event.getDispatcher());
    }

    /**
     * After server fully starts (recipes loaded from datapacks, world loaded),
     * inject all saved custom recipes into the RecipeManager.
     * This makes them visible to vanilla crafting tables immediately.
     */
    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        RecipeInjector.injectAll(event.getServer());
    }

    /**
     * After /reload or when a player joins, the RecipeManager is rebuilt
     * from datapacks — wiping our injected recipes. Re-inject them.
     *
     * OnDatapackSyncEvent fires:
     *   - With null player → after /reload (recipes rebuilt for everyone)
     *   - With non-null player → player joined (recipes sent to that player)
     *
     * We re-inject in both cases since it's idempotent (clears old injections first).
     */
    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent event) {
        RecipeInjector.injectAll(event.getPlayerList().getServer());
    }
}
