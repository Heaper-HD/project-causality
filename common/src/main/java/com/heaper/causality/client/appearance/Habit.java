package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.MaterialCodecs;
import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Set;

public record Habit(String name, Set<MaterialForm> forms) {

    public static final Codec<Habit> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(Habit::name),
            MaterialCodecs.FORM.listOf()
                    .xmap(Set::copyOf, List::copyOf)
                    .fieldOf("forms")
                    .forGetter(Habit::forms)
    ).apply(i, Habit::new));
}
