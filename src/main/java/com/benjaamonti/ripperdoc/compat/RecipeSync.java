//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.compat;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.registry.ModRecipes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

// Recipes stay on the server unless it sends them. The Engineering Table's are needed on the
// client too, for its slots, blueprint tooltips and JEI.
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class RecipeSync {
    private RecipeSync() {}

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.sendRecipes(ModRecipes.ENGINEERING.get());
    }

    @EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
    public static final class Client {
        private Client() {}

        @SubscribeEvent
        public static void onRecipesReceived(RecipesReceivedEvent event) {
            Components.setClientRecipes(event.getRecipeMap().byType(ModRecipes.ENGINEERING.get()));
        }
    }
}
*///?}
