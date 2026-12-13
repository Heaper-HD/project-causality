package com.heaper.causality.client;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.client.appearance.AppearanceLoader;
import com.heaper.causality.client.appearance.ComponentItemTint;
import com.heaper.causality.client.appearance.DynamicBlockModel;
import com.heaper.causality.client.appearance.DynamicItemModel;
import com.heaper.causality.client.screen.ItemPortScreen;
import com.heaper.causality.registry.ModBlocks;
import com.heaper.causality.registry.ModMenus;
import com.heaper.causality.registry.ModMultiblocks;
import com.heaper.causality.registry.ModPorts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.Collection;
import java.util.List;

public class ClientSetup {

    private ClientSetup() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ClientSetup::onRegisterMenuScreens);
        modEventBus.addListener(ClientSetup::onItemTints);
        modEventBus.addListener(ClientSetup::onBlockTints);
        modEventBus.addListener(ClientSetup::onAddReloadListeners);
        modEventBus.addListener(ClientSetup::onRegisterItemModelTypes);
        modEventBus.addListener(ClientSetup::onRegisterBlockStateModels);
    }

    private static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ITEM_PORT.get(), ItemPortScreen::new);
    }

    private static void onItemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(id("component_tint"), ComponentItemTint.CODEC);
    }

    private static void onBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        ComponentTint.bootstrap();
        event.register(List.of(new ComponentTint()), blocks(ModBlocks.all().values()));

        CasingTint casing = new CasingTint();
        event.register(List.of(casing), blocks(ModPorts.allItem().values()));
        event.register(List.of(casing), blocks(ModMultiblocks.all().values()));
    }

    private static void onAddReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(AppearanceLoader.ID, AppearanceLoader.INSTANCE);
    }

    private static void onRegisterItemModelTypes(RegisterItemModelsEvent event) {
        event.register(id("material"), DynamicItemModel.Unbaked.CODEC);
    }

    private static void onRegisterBlockStateModels(RegisterBlockStateModels event) {
        event.registerModel(id("machine_face"), DynamicBlockModel.Unbaked.CODEC);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ProjectCausality.MODID, path);
    }

    private static Block[] blocks(Collection<? extends DeferredBlock<? extends Block>> holders) {
        return holders.stream().map(DeferredBlock::get).toArray(Block[]::new);
    }
}
