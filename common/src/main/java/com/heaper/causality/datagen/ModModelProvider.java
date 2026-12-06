package com.heaper.causality.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.heaper.causality.ProjectCausality;
import com.heaper.causality.block.*;
import com.heaper.causality.client.appearance.*;
import com.heaper.causality.core.material.MaterialStack;
import com.heaper.causality.material.MaterialItem;
import com.heaper.causality.multiblock.MultiblockDefinition;
import com.heaper.causality.registry.ModBlocks;
import com.heaper.causality.registry.ModItems;
import com.heaper.causality.registry.ModMultiblocks;
import com.heaper.causality.registry.ModPorts;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.*;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;

public class ModModelProvider extends ModelProvider {

    public ModModelProvider(PackOutput output) {
        super(output, ProjectCausality.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        loadAppearances();
        TextureReport.generate();
        AppearanceSchemaGenerator.generate();
        materialItems(itemModels);
        componentBlocks(blockModels);
        controllers(blockModels);
        ports(blockModels);
        fluidPorts(blockModels);
    }

    private static void loadAppearances() {
        Path root = DatagenPaths.appearances();

        AppearanceRegistry.loadSets(read(root.resolve("sets"), TextureSet.CODEC));
        AppearanceRegistry.loadHabits(read(root.resolve("habits"), Habit.CODEC));
        AppearanceRegistry.loadOverlays(read(root.resolve("overlays"), Overlay.CODEC));

        Map<Identifier, Map<com.heaper.causality.core.material.Material, Appearance>> files =
                read(root.resolve("materials"), Appearance.FILE);
        if (files.isEmpty())
            throw new IllegalStateException("no appearance files found in " + root.resolve("materials"));

        AppearanceRegistry.loadEntries(AppearanceLoader.flatten(files));
        List<com.heaper.causality.core.material.Material> undeclared = AppearanceRegistry.bake();
        if (!undeclared.isEmpty())
            throw new IllegalStateException("no appearance declared for: " + undeclared);
    }

    private static <T> Map<Identifier, T> read(Path dir, Codec<T> codec) {
        if (!Files.isDirectory(dir)) return Map.of();

        Map<Identifier, T> out = new LinkedHashMap<>();
        List<Path> files;

        try (Stream<Path> stream = Files.list(dir)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .filter(p -> !p.getFileName().toString().endsWith(".schema.json"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("failed to list " + dir, e);
        }

        for (Path file : files) {
            String name = file.getFileName().toString();
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonElement json = JsonParser.parseReader(reader);
                out.put(Identifier.fromNamespaceAndPath(ProjectCausality.MODID,
                        name.substring(0, name.length() - ".json".length())),
                        codec.parse(JsonOps.INSTANCE, json).getOrThrow());
            } catch (Exception e) {
                throw new IllegalStateException("failed to load " + name, e);
            }
        }
        return out;
    }

    private static Path resourceRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            boolean build = Files.exists(dir.resolve("build.gradle"))
                    || Files.exists(dir.resolve("build.gradle.kts"));
            if (build && Files.isDirectory(dir.resolve("src/main/resources")))
                return dir.resolve("src/main/resources");
            dir = dir.getParent();
        }
        throw new IllegalStateException("could not locate te module root from " + Path.of("").toAbsolutePath());
    }

    private void materialItems(ItemModelGenerators itemModels) {
        for (Map.Entry<MaterialStack, DeferredItem<MaterialItem>> entry : ModItems.all().entrySet()) {
            MaterialStack stack = entry.getKey();
            itemModels.itemModelOutput.accept(entry.getValue().get(),
                    new DynamicItemModel.Unbaked(stack.material(), stack.form()));
        }
    }

    private void componentBlocks(BlockModelGenerators blockModels) {
        for (Map.Entry<ModBlocks.ComponentKey, DeferredBlock<Block>> entry : ModBlocks.all().entrySet()) {
            ModBlocks.ComponentKey key = entry.getKey();
            Appearance appearance = AppearanceRegistry.appearance(key.material());
            if (appearance == null)
                throw new IllegalStateException("component material " + key.material().id()
                        + " (" + key.type().id() + ") has no appearance");

            cube(blockModels, entry.getValue().get(),
                    BlockTexturePaths.component(appearance.set(), key.type()),
                    AppearanceRegistry.color(key.material()));
        }
    }

    private Identifier machineFace(BlockModelGenerators blockModels, Block block,
                                   Identifier front, String suffix) {
        TextureMapping mapping = new TextureMapping()
                .put(ModModelTemplates.CASING, new Material(BlockTexturePaths.casing()))
                .put(ModModelTemplates.FRONT, new Material(front));

        return ModModelTemplates.MACHINE_FACE.createWithSuffix(
                block, suffix, mapping, blockModels.modelOutput);
    }

    private void ports(BlockModelGenerators blockModels) {
        for (Map.Entry<ModPorts.ItemKey, DeferredBlock<ItemPortBlock>> entry : ModPorts.all().entrySet()) {
            ModPorts.ItemKey key = entry.getKey();
            Block block = entry.getValue().get();

            Identifier model = machineFace(blockModels, block,
                    BlockTexturePaths.port(key.size(), key.direction()), "");

            blockModels.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                            .with(BlockModelGenerators.ROTATION_FACING));

            blockModels.registerSimpleItemModel(block, model);
        }
    }

    private void fluidPorts(BlockModelGenerators blockModels) {
        for (Map.Entry<ModPorts.FluidKey, DeferredBlock<FluidPortBlock>> entry : ModPorts.allFluid().entrySet()) {
            ModPorts.FluidKey key = entry.getKey();
            Block block = entry.getValue().get();

            Identifier model = machineFace(blockModels, block,
                    BlockTexturePaths.fluidPort(key.spec().tier(), key.direction()), "");

            blockModels.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                            .with(BlockModelGenerators.ROTATION_FACING));

            blockModels.registerSimpleItemModel(block, model);
        }
    }

    private void controllers(BlockModelGenerators blockModels) {
        for (Map.Entry<MultiblockDefinition, DeferredBlock<MultiblockControllerBlock>> entry : ModMultiblocks.all().entrySet()) {
            MultiblockDefinition definition = entry.getKey();
            Block block = entry.getValue().get();

            Map<MachineState, Identifier> models = new EnumMap<>(MachineState.class);
            for (MachineState state : MachineState.values())
                models.put(state, machineFace(blockModels, block,
                        BlockTexturePaths.controllerFace(definition, state),
                        "_" + state.getSerializedName()));

            PropertyDispatch.C1<MultiVariant, MachineState> dispatch =
                    PropertyDispatch.initial(MultiblockControllerBlock.STATE);

            for (MachineState state : MachineState.values())
                dispatch = dispatch.select(state, BlockModelGenerators.plainVariant(models.get(state)));

            blockModels.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(block)
                            .with(dispatch)
                            .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));

            blockModels.registerSimpleItemModel(block, models.get(MachineState.OFF));
        }
    }

    private void cube(BlockModelGenerators blockModels, Block block, Identifier texture, int color) {
        Identifier model = ModModelTemplates.TINTED_CUBE_ALL.create(
                block, TextureMapping.cube(new Material(texture)), blockModels.modelOutput);

        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                block, BlockModelGenerators.plainVariant(model)));

        blockModels.itemModelOutput.accept(
                block.asItem(), ItemModelUtils.tintedModel(model, new ComponentItemTint()));
    }
}
