package com.heaper.causality.client.appearance;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.block.entity.MachinePortBE;
import com.heaper.causality.block.entity.MultiblockControllerBE;
import com.heaper.causality.component.ComponentTypes;
import com.heaper.causality.core.material.Material;
import com.heaper.causality.datagen.BlockTexturePaths;
import com.heaper.causality.datagen.ModModelTemplates;
import com.mojang.math.OctahedralGroup;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.model.generators.blockstate.CustomBlockStateModelBuilder;
import net.neoforged.neoforge.client.model.generators.blockstate.UnbakedMutator;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DynamicBlockModel implements DynamicBlockStateModel {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectCausality.LOGGER + ".DynamicBlockModel");

    private final Map<Identifier, BlockStateModelPart> bySet;
    private final BlockStateModelPart unformed;

    private DynamicBlockModel(Map<Identifier, BlockStateModelPart> bySet, BlockStateModelPart unformed) {
        this.bySet = Map.copyOf(bySet);
        this.unformed = unformed;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        parts.add(partFor(level.getBlockEntity(pos)));
    }

    private BlockStateModelPart partFor(@Nullable BlockEntity be) {
        Material material = switch (be) {
            case MachinePortBE port -> port.formedMaterial();
            case MultiblockControllerBE controller -> controller.casingMaterial();
            case null, default -> null;
        };
        if (material == null) return unformed;

        Appearance appearance = AppearanceRegistry.appearance(material);

        LOGGER.info("partFor {} -> {} present={}",
                material == null ? "null" : material.id(),
                appearance == null ? "no appearance" : appearance.set(),
                appearance != null && bySet.containsKey(appearance.set()));

        return appearance == null ? unformed : bySet.getOrDefault(appearance.set(), unformed);
    }

    @Override
    public net.minecraft.client.resources.model.sprite.Material.Baked particleMaterial() {
        return unformed.particleMaterial();
    }

    @Override
    public @BakedQuad.MaterialFlags int materialFlags() {
        return unformed.materialFlags();
    }

    private record Part(QuadCollection quads, net.minecraft.client.resources.model.sprite.Material.Baked particle) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return quads.getQuads(direction);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return true;
        }

        @Override
        public net.minecraft.client.resources.model.sprite.Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        public @BakedQuad.MaterialFlags int materialFlags() {
            return 0;
        }
    }

    private record CasingState(ModelState delegate, Identifier casing) implements ModelState {
        @Override
        public Transformation transformation() {
            return delegate.transformation();
        }

        @Override
        public Matrix4fc faceTransformation(Direction face) {
            return delegate.faceTransformation(face);
        }

        @Override
        public Matrix4fc inverseFaceTransformation(Direction face) {
            return delegate.inverseFaceTransformation(face);
        }
    }

    public record Unbaked(Identifier template, Identifier front, Direction facing) implements CustomUnbakedBlockStateModel {
        private static final Map<Direction, BlockModelRotation> ROTATIONS =
                Util.makeEnumMap(Direction.class, dir -> switch (dir) {
                    case NORTH -> BlockModelRotation.IDENTITY;
                    case EAST -> BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_Y_90);
                    case SOUTH -> BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_Y_180);
                    case WEST -> BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_Y_270);
                    case DOWN -> BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_X_90);
                    case UP -> BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_X_270);
                });

        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("template").forGetter(Unbaked::template),
                Identifier.CODEC.fieldOf("front").forGetter(Unbaked::front),
                Direction.CODEC.fieldOf("facing").forGetter(Unbaked::facing)
        ).apply(i, Unbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(template);
        }

        @Override
        public BlockStateModel bake(ModelBaker modelBaker) {
            ResolvedModel model = modelBaker.getModel(template);

            Map<Identifier, BlockStateModelPart> bySet = new HashMap<>();
            AppearanceRegistry.allSets().keySet().forEach(set ->
                    bySet.put(set, part(model, modelBaker,
                            BlockTexturePaths.component(set, ComponentTypes.CASING))));

            LOGGER.info("baked {} sets for {} facing {}", bySet.size(), front.getPath(), facing);

            return new DynamicBlockModel(bySet,
                    part(model, modelBaker, BlockTexturePaths.unformedBase()));
        }

        private BlockStateModelPart part(ResolvedModel model, ModelBaker baker, Identifier casing) {
            ModelDebugName name = () -> front.getPath() + "/" + casing.getPath();
            TextureSlots slots = slots(model, casing, name);

            LOGGER.info("{} -> casing={} front={}",
                    name.debugName(),
                    slots.getMaterial("casing"),
                    slots.getMaterial("front"));

            ModelState state = new CasingState(ROTATIONS.get(facing).withUvLock(), casing);
            QuadCollection quads = model.bakeTopGeometry(slots, baker, state);

            BakedQuad first = quads.getAll().isEmpty() ? null : quads.getAll().getFirst();
            LOGGER.info("{} -> quads@{} n={} sprite={}",
                    name.debugName(),
                    System.identityHashCode(quads),
                    quads.getAll().size(),
                    first == null ? "none" : first.materialInfo().sprite().contents().name());

            return new Part(quads, ResolvedModel.resolveParticleMaterial(slots, baker, name));
        }

        private TextureSlots slots(ResolvedModel model, Identifier casing, ModelDebugName name) {
            TextureSlots.Data mine = new TextureSlots.Data.Builder()
                    .addTexture(ModModelTemplates.CASING.getId(), new net.minecraft.client.resources.model.sprite.Material(casing))
                    .addTexture(ModModelTemplates.FRONT.getId(), new net.minecraft.client.resources.model.sprite.Material(front))
                    .addTexture("particle", new net.minecraft.client.resources.model.sprite.Material(casing))
                    .build();

            TextureSlots.Resolver resolve = new TextureSlots.Resolver();
            for (ResolvedModel m = model; m != null; m = m.parent()) {
                resolve.addLast(m.wrapped().textureSlots());
            }
            resolve.addFirst(mine);

            return resolve.resolve(name);
        }
    }
}
