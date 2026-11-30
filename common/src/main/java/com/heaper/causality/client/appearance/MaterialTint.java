package com.heaper.causality.client.appearance;

import com.heaper.causality.client.ComponentTint;
import com.heaper.causality.material.MaterialItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record MaterialTint(int layer) implements ItemTintSource {

    public static final MapCodec<MaterialTint> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("layer").forGetter(MaterialTint::layer)
    ).apply(i, MaterialTint::new));

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel clientLevel, @Nullable LivingEntity livingEntity) {
        if (stack.getItem() instanceof MaterialItem item) {
            List<Layer> layers = AppearanceRegistry.get(item.material()).layers(item.form());
            if (layer < 0 || layer >= layers.size()) return 0xFFFFFFFF;
            return 0xFF000000 | layers.get(layer).tint().resolve(item.material());
        }

        if (stack.getItem() instanceof BlockItem blockItem) {
            return 0xFF000000 | ComponentTint.colorOf(blockItem.getBlock());
        }

        return 0xFFFFFFFF;
    }

    @Override
    public MapCodec<? extends ItemTintSource> type() {
        return CODEC;
    }
}
