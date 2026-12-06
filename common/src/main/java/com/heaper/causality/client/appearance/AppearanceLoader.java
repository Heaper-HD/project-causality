package com.heaper.causality.client.appearance;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.heaper.causality.ProjectCausality;
import com.heaper.causality.core.material.Material;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class AppearanceLoader implements PreparableReloadListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectCausality.LOGGER.getName() +  ".AppearanceLoader");

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(ProjectCausality.MODID, "appearances");
    public static final AppearanceLoader INSTANCE = new AppearanceLoader();

    @Override
    public void prepareSharedState(SharedState currentReload) {
        AppearanceRegistry.invalidate();
    }

    @Override
    public CompletableFuture<Void> reload(SharedState sharedState, Executor executor, PreparationBarrier preparationBarrier, Executor executor1) {
        return preparationBarrier.wait(null).thenRun(() -> {});
    }

    public static void loadAll(ResourceManager resourceManager) {
        AppearanceRegistry.loadSets(load(resourceManager, "appearances/sets", TextureSet.CODEC));
        AppearanceRegistry.loadHabits(load(resourceManager, "appearances/habits", Habit.CODEC));
        AppearanceRegistry.loadOverlays(load(resourceManager, "appearances/overlays", Overlay.CODEC));
        AppearanceRegistry.loadEntries(flatten(load(resourceManager, "appearances/materials", Appearance.FILE)));
        AppearanceRegistry.bake();
    }

    private static <T> Map<Identifier, T> load(ResourceManager resourceManager, String dir, Codec<T> codec) {
        FileToIdConverter converter = FileToIdConverter.json(dir);
        Map<Identifier, T> out = new HashMap<>();

        for (Map.Entry<Identifier, Resource> entry : converter.listMatchingResources(resourceManager).entrySet()) {
            Identifier file = entry.getKey();
            if (file.getPath().endsWith(".schema.json")) continue;

            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement json = JsonParser.parseReader(reader);
                out.put(converter.fileToId(file), codec.parse(JsonOps.INSTANCE, json).getOrThrow());
            } catch (Exception e) {
                LOGGER.error("Failed to load {}", file, e);
            }
        }
        return out;
    }

    public static Map<Material, Appearance> flatten(Map<Identifier, Map<Material, Appearance>> load) {
        Map<Material, Appearance> out = new HashMap<>();
        Map<Material, Identifier> origin = new HashMap<>();

        load.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                .forEach(file -> file.getValue().forEach((material, appearance) -> {
                    Identifier previous = origin.put(material, file.getKey());
                    if (previous != null)
                        LOGGER.warn("{} defined in both {} and {}; {} wins",
                                material, previous, file.getKey(), file.getKey());
                    out.put(material, appearance);
                }));

        return out;
    }
}
