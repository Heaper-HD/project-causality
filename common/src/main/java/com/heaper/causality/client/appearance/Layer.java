package com.heaper.causality.client.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Layer(String texture, LayerTint tint) {

    public static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("texture").forGetter(Layer::texture),
            LayerTint.CODEC.optionalFieldOf("tint", LayerTint.OWN).forGetter(Layer::tint)
    ).apply(i, Layer::new));

    public static Layer of(String texture) {
        return new Layer(texture, LayerTint.OWN);
    }

    public static Layer untinted(String texture) {
        return new Layer(texture, LayerTint.NONE);
    }

    public static Layer fixed(String texture, int rgb) {
        return new Layer(texture, new LayerTint.Fixed(rgb));
    }
}
