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
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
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

    private static Path resourceRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            if (Files.exists(dir.resolve("build.gradle")) || Files.exists(dir.resolve("build.gradle.tks")))
                return dir.resolve("src/main/resources");
            dir = dir.getParent();
        }
        throw new IllegalStateException("could not locate te module root from " + Path.of("").toAbsolutePath());
    }

    private static void loadAppearances() {
        Path dir = Path.of(resourceRoot() + "/assets/" + ProjectCausality.MODID + "/appearances");

        Map<com.heaper.causality.core.material.Material, AppearanceEntry> merged = new LinkedHashMap<>();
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
            try {
                JsonElement json = JsonParser.parseReader(Files.newBufferedReader(file));
                AppearanceFile parsed = AppearanceFile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();

                parsed.materials().forEach((material, entry) -> {
                    if (merged.put(material, entry) != null)
                        ProjectCausality.LOGGER.warn("duplicate appearance for {} in {}",
                                material.id(), file.getFileName());
                });
            } catch (Exception e) {
                throw new IllegalStateException("failed to load " + file.getFileName(), e);
            }
        }

        if (merged.isEmpty()) throw new IllegalStateException("no appearance files found in " + dir);

        AppearanceRegistry.load(merged);
    }

    private void materialItems(ItemModelGenerators itemModels) {
        for (Map.Entry<MaterialStack, DeferredItem<MaterialItem>> entry : ModItems.all().entrySet()) {
            MaterialStack stack = entry.getKey();
            MaterialItem item = entry.getValue().get();

            List<Layer> layers = AppearanceRegistry.get(stack.material()).layers(stack.form());
            Identifier model = ModelLocationUtils.getModelLocation(item);

            TextureMapping mapping = new TextureMapping();
            for (int i = 0; i < layers.size(); i++) {
                mapping.put(ModModelTemplates.layerSlot(i),
                        material("item/" + layers.get(i).texture()));
            }

            ModModelTemplates.layeredItem(layers.size())
                    .create(model, mapping, itemModels.modelOutput);

            if (layers.size() == 1 && layers.getFirst().tint() instanceof LayerTint.None) {
                itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
                continue;
            }

            ItemTintSource[] tints = new ItemTintSource[layers.size()];
            for (int i = 0; i < layers.size(); i++) {
                tints[i] = new MaterialTint(i);
            }

            itemModels.itemModelOutput.accept(item, ItemModelUtils.tintedModel(model, tints));
        }
    }

    private void componentBlocks(BlockModelGenerators blockModels) {
        for (Map.Entry<ModBlocks.ComponentKey, DeferredBlock<Block>> entry : ModBlocks.all().entrySet()) {
            ModBlocks.ComponentKey key = entry.getKey();
            Appearance appearance = AppearanceRegistry.get(key.material());

            cube(blockModels, entry.getValue().get(),
                    "block/" + appearance.set().folder() + "/" + key.type().id(),
                    appearance.color());
        }
    }

    private Identifier machineFace(BlockModelGenerators blockModels, Block block,
                                   TextureSet set, String frontPath, String suffix) {
        TextureMapping mapping = new TextureMapping()
                .put(ModModelTemplates.CASING, material("block/" + set.folder() + "/casing"))
                .put(ModModelTemplates.FRONT, material(frontPath));

        return ModModelTemplates.MACHINE_FACE.createWithSuffix(
                block, suffix + "_" + set.folder(), mapping, blockModels.modelOutput);
    }

    private void ports(BlockModelGenerators blockModels) {
        for (Map.Entry<ModPorts.ItemKey, DeferredBlock<ItemPortBlock>> entry : ModPorts.all().entrySet()) {
            ModPorts.ItemKey key = entry.getKey();
            Block block = entry.getValue().get();

            String front = "block/port/" + key.size().prefix() + "_"
                    + key.direction().name().toLowerCase(Locale.ROOT);

            Map<TextureSet, Identifier> models = new EnumMap<>(TextureSet.class);
            for (TextureSet set : TextureSet.values())
                models.put(set, machineFace(blockModels, block ,set , front, ""));

            PropertyDispatch.C1<MultiVariant, TextureSet> dispatch =
                    PropertyDispatch.initial(MachinePortBlock.APPEARANCE);

            for (TextureSet set : TextureSet.values())
                dispatch = dispatch.select(set, BlockModelGenerators.plainVariant(models.get(set)));

            blockModels.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(block)
                            .with(dispatch)
                            .with(BlockModelGenerators.ROTATION_FACING));

            blockModels.registerSimpleItemModel(block, models.get(TextureSet.METALLIC));
        }
    }

    private void fluidPorts(BlockModelGenerators blockModels) {
        for (Map.Entry<ModPorts.FluidKey, DeferredBlock<FluidPortBlock>> entry : ModPorts.allFluid().entrySet()) {
            ModPorts.FluidKey key = entry.getKey();
            Block block = entry.getValue().get();

            String front = "block/port/fluid_" + key.spec().tier().prefix() + "_"
                    + key.direction().name().toLowerCase(Locale.ROOT);

            Map<TextureSet, Identifier> models = new EnumMap<>(TextureSet.class);
            for (TextureSet set : TextureSet.values())
                models.put(set, machineFace(blockModels, block ,set , front, ""));

            PropertyDispatch.C1<MultiVariant, TextureSet> dispatch =
                    PropertyDispatch.initial(MachinePortBlock.APPEARANCE);
            for (TextureSet set : TextureSet.values())
                dispatch = dispatch.select(set, BlockModelGenerators.plainVariant(models.get(set)));

            blockModels.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(block)
                            .with(dispatch)
                            .with(BlockModelGenerators.ROTATION_FACING));

            blockModels.registerSimpleItemModel(block, models.get(TextureSet.METALLIC));
        }
    }

    private void controllers(BlockModelGenerators blockModels) {
        for (Map.Entry<MultiblockDefinition, DeferredBlock<MultiblockControllerBlock>> entry : ModMultiblocks.all().entrySet()) {
            MultiblockDefinition definition = entry.getKey();
            Block block = entry.getValue().get();

            Map<MachineState, Map<TextureSet, Identifier>> models =
                    new EnumMap<>(MachineState.class);

            Map<TextureSet, Identifier> off = new EnumMap<>(TextureSet.class);
            Map<TextureSet, Identifier> on = new EnumMap<>(TextureSet.class);

            for (MachineState state : MachineState.values()) {
                Map<TextureSet, Identifier> perSet = new EnumMap<>(TextureSet.class);

                for (TextureSet set : TextureSet.values()) {
                    perSet.put(set, machineFace(blockModels, block, set,
                            "block/" + definition.frontTexture() + "_" + state.getSerializedName(),
                            "_" + state.getSerializedName()));
                }

                models.put(state, perSet);
            }

            PropertyDispatch.C2<MultiVariant, MachineState, TextureSet> dispatch =
                    PropertyDispatch.initial(
                            MultiblockControllerBlock.STATE,
                            MultiblockControllerBlock.APPEARANCE);

            for (MachineState state : MachineState.values())
                for (TextureSet set : TextureSet.values())
                    dispatch = dispatch.select(state, set,
                            BlockModelGenerators.plainVariant(models.get(state).get(set)));

            blockModels.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(block)
                            .with(dispatch)
                            .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));

            blockModels.registerSimpleItemModel(block,
                    models.get(MachineState.OFF).get(TextureSet.METALLIC));
        }
    }

    private void cube(BlockModelGenerators blockModels, Block block, String texturePath, int color) {
        Identifier texture =
                Identifier.fromNamespaceAndPath(ProjectCausality.MODID, texturePath);

        Identifier model = ModModelTemplates.TINTED_CUBE_ALL.create(
                block, TextureMapping.cube(new Material(texture)), blockModels.modelOutput);

        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                block, BlockModelGenerators.plainVariant(model)));

        blockModels.itemModelOutput.accept(
                block.asItem(), ItemModelUtils.tintedModel(model, new MaterialTint(0)));
    }

    private void orientable(BlockModelGenerators blockModels, Block block, String frontPath, String sidePath, boolean horizontalOnly) {
        TextureMapping mapping = new TextureMapping()
                .put(TextureSlot.FRONT, material(frontPath))
                .put(TextureSlot.SIDE, material(sidePath))
                .put(TextureSlot.TOP, material(sidePath));

        Identifier model = ModelTemplates.CUBE_ORIENTABLE.create(
                block, mapping, blockModels.modelOutput);

        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                        .with(horizontalOnly
                                ? BlockModelGenerators.ROTATION_HORIZONTAL_FACING
                                : BlockModelGenerators.ROTATION_FACING));

        blockModels.registerSimpleItemModel(block, model);
    }

    private static Material material(String path) {
        return new Material(Identifier.fromNamespaceAndPath(ProjectCausality.MODID, path));
    }
}
