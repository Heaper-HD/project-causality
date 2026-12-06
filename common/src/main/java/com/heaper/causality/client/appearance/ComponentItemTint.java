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

public record ComponentItemTint() implements ItemTintSource {

    public static final MapCodec<ComponentItemTint> CODEC = MapCodec.unit(new ComponentItemTint());

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel clientLevel, @Nullable LivingEntity livingEntity) {
        return stack.getItem() instanceof BlockItem item
                ? 0xFF000000 | ComponentTint.colorOf(item.getBlock())
                : 0xFFFFFFFF;
    }

    @Override
    public MapCodec<? extends ItemTintSource> type() {
        return CODEC;
    }
}
