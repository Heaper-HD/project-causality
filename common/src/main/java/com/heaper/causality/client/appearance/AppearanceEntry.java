package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialCodecs;
import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record AppearanceEntry(
        Optional<TextureSet> set,
        Optional<Integer> color,
        Map<MaterialForm, Layer> exclusives,
        Optional<Habit> habit,
        Optional<Inclusion> inclusion,
        List<Decoration> decorations) {

    public static final Codec<AppearanceEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            TextureSet.CODEC.optionalFieldOf("set").forGetter(AppearanceEntry::set),
            HexCodec.CODEC.optionalFieldOf("color").forGetter(AppearanceEntry::color),
            Codec.unboundedMap(MaterialCodecs.FORM, Layer.CODEC).optionalFieldOf("exclusives", Map.of()).forGetter(AppearanceEntry::exclusives),
            Habit.CODEC.optionalFieldOf("habit").forGetter(AppearanceEntry::habit),
            Inclusion.CODEC.optionalFieldOf("inclusion").forGetter(AppearanceEntry::inclusion),
            Decoration.CODEC.listOf().optionalFieldOf("decorations", List.of()).forGetter(AppearanceEntry::decorations)
    ).apply(i, AppearanceEntry::new));

    public Appearance applyTo(Appearance derived) {
        return new Appearance(
                set.orElse(derived.set()),
                color.orElse(derived.color()),
                exclusives.isEmpty() ? derived.exclusives() : exclusives,
                habit.orElse(derived.habit()),
                inclusion.orElse(derived.inclusion()),
                decorations.isEmpty() ? derived.decorations() : decorations);
    }

    public static AppearanceEntry fullyFrom(Appearance a) {
        return new AppearanceEntry(
                Optional.of(a.set()),
                Optional.of(a.color()),
                a.exclusives(),
                Optional.ofNullable(a.habit()),
                Optional.ofNullable(a.inclusion()),
                a.decorations());
    }
}
