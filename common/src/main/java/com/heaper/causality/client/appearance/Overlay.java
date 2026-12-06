package com.heaper.causality.client.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record Overlay(String name, LayerTint tint, BlendMode blend, Set<Identifier> sets) {

    public static final Codec<Overlay> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(Overlay::name),
            LayerTint.CODEC.fieldOf("tint").forGetter(Overlay::tint),
            BlendMode.CODEC.optionalFieldOf("blend", BlendMode.ALPHA).forGetter(Overlay::blend),
            Identifier.CODEC.listOf().xmap(Set::copyOf, List::copyOf).fieldOf("sets").forGetter(Overlay::sets)
    ).apply(i, Overlay::new));

    public record Ref(Identifier id, Optional<LayerTint> tint) {
        public static final Codec<Ref> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Ref::id),
                LayerTint.CODEC.optionalFieldOf("tint").forGetter(Ref::tint)
        ).apply(i, Ref::new));
    }
}
