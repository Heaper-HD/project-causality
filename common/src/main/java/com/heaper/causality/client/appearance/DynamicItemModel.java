package com.heaper.causality.client.appearance;

import com.google.common.base.Suppliers;
import com.heaper.causality.ProjectCausality;
import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialCodecs;
import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Supplier;

public final class DynamicItemModel implements ItemModel {
    private static final Identifier GENERATED = Identifier.withDefaultNamespace("item/generated");
    private static final ModelState IDENTITY = new ModelState() {};

    private final List<BakedQuad> quads;
    private final int[] tints;
    private final ItemTransforms transforms;
    private final Matrix4fc localTransform;
    private final Supplier<Vector3fc[]> extents;

    private DynamicItemModel(List<BakedQuad> quads, int[] tints,
                             ItemTransforms transforms, Matrix4fc localTransform) {
        this.quads = quads;
        this.tints = tints;
        this.transforms = transforms;
        this.localTransform = localTransform;
        this.extents = Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(quads));
    }

    @Override
    public void update(ItemStackRenderState itemStackRenderState, ItemStack itemStack, ItemModelResolver itemModelResolver, ItemDisplayContext itemDisplayContext, @Nullable ClientLevel clientLevel, @Nullable ItemOwner itemOwner, int i) {
        itemStackRenderState.appendModelIdentityElement(this);
        ItemStackRenderState.LayerRenderState layer = itemStackRenderState.newLayer();

        IntList tintLayers = layer.tintLayers();
        for (int tint : tints) tintLayers.add(0xFF000000 | tint);

        layer.setExtents(extents);
        layer.setLocalTransform(localTransform);
        layer.setItemTransform(transforms.getTransform(itemDisplayContext));
        layer.setUsesBlockLight(false);
        layer.prepareQuadList().addAll(quads);
    }

    public record Unbaked(Material material, MaterialForm form) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                MaterialCodecs.MATERIAL.fieldOf("material").forGetter(Unbaked::material),
                MaterialCodecs.FORM.fieldOf("form").forGetter(Unbaked::form)
        ).apply(i, Unbaked::new));

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(GENERATED);
        }

        @Override
        public ItemModel bake(BakingContext bakingContext, Matrix4fc matrix4fc) {
            ResolvedLayer[] layers = AppearanceRegistry.baked(material).layers(form);
            if (layers.length == 0) return bakingContext.missingItemModel(matrix4fc);

            ModelBaker baker = bakingContext.blockModelBaker();
            ModelDebugName name = () -> material.id() + "/" + form;

            QuadCollection.Builder builder = new QuadCollection.Builder();
            int[] tints = new int[layers.length];

            for (int i = 0; i < layers.length; i++) {
                net.minecraft.client.resources.model.sprite.Material.Baked sprite = baker.materials().get(
                        new net.minecraft.client.resources.model.sprite.Material(layers[i].texture()), name);

                builder.addAll(baker.compute(new ItemModelGenerator.ItemLayerKey(sprite, IDENTITY, i)));
                tints[i] = layers[i].tint();
            }

            ItemTransforms transforms = baker.getModel(GENERATED).getTopTransforms();
            return new DynamicItemModel(builder.build().getAll(), tints, transforms, matrix4fc);
        }
    }
}
