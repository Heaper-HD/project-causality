package com.heaper.causality.client.appearance;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.core.material.Material;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AppearanceReloadListener extends SimpleJsonResourceReloadListener<AppearanceFile> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(ProjectCausality.MODID, "appearance_listener");
    public static final AppearanceReloadListener INSTANCE = new AppearanceReloadListener();
    private final Map<Material, AppearanceEntry> values = new HashMap<>();

    private AppearanceReloadListener() {
        super(AppearanceFile.CODEC, FileToIdConverter.json("appearances"));
    }

    @Override
    protected void apply(Map<Identifier, AppearanceFile> preparations, ResourceManager resourceManager, ProfilerFiller profilerFiller) {
        values.clear();
        preparations.values().forEach(file -> values.putAll(file.materials()));

        AppearanceRegistry.load(values);
    }

    @Nullable
    public AppearanceEntry get(Material id) {
        return values.get(id);
    }

    public Map<Material, AppearanceEntry> getAll() {
        return Collections.unmodifiableMap(values);
    }
}
