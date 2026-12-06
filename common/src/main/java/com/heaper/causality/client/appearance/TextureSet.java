package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.MaterialCodecs;
import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record TextureSet(String name, Set<MaterialForm> forms, Optional<Identifier> fallback) {

    public static final Codec<TextureSet> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("name").forGetter(TextureSet::name),
        MaterialCodecs.FORM.listOf()
                .xmap(Set::copyOf, List::copyOf)
                .fieldOf("forms")
                .forGetter(TextureSet::forms),
        Identifier.CODEC.optionalFieldOf("fallback").forGetter(TextureSet::fallback)
    ).apply(i, TextureSet::new));
}
