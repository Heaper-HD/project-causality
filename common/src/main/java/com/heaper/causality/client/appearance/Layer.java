package com.heaper.causality.client.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

public record Layer(Identifier texture, LayerTint tint) {

    public static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("texture").forGetter(Layer::texture),
            LayerTint.CODEC.optionalFieldOf("tint", LayerTint.OWN).forGetter(Layer::tint)
    ).apply(i, Layer::new));

    public static Layer of(Identifier texture) {
        return new Layer(texture, LayerTint.OWN);
    }

    public static Layer untinted(Identifier texture) {
        return new Layer(texture, LayerTint.NONE);
    }

    public static Layer fixed(Identifier texture, int rgb) {
        return new Layer(texture, new LayerTint.Fixed(rgb));
    }
}
