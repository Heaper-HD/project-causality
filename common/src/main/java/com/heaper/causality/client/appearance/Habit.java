package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public enum Habit implements StringRepresentable {
    CUBIC("Interlocking cubes at varied angles. Pyrite, galena."),
    OCTAHEDRAL("Eight-sided bipyramids — diamond outline. Magnetite, spinel."),
    PRISMATIC("Long six-sided columns with pointed terminations. Quartz, apatite."),
    TABULAR("Flat plates stacked like pages. Barite, plate hematite."),
    BOTRYOIDAL("Rounded bubbly mounds, like a bunch of grapes. Kidney ore, malachite."),
    ACICULAR("Fine needles radiating from a point. Rutile, goethite."),
    MASSIVE("No visible crystal form — a solid lump. The default when nothing else fits.");

    private final String description;

    public static final Codec<Habit> CODEC = StringRepresentable.fromEnum(Habit::values);

    private static final Set<String> FAMILIES = Set.of("crystal", "chunk");

    Habit(String description) {
        this.description = description;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String description() {
        return description;
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public boolean appliesTo(MaterialForm form) {
        return FAMILIES.contains(form.family());
    }

    public Layer layerFor(MaterialForm form) {
        return new Layer("habit/" + id() + "/" + form.family(), LayerTint.OWN);
    }

    public Set<String> requiredTextures() {
        return FAMILIES.stream()
                .map(f -> "item/habit/" + id() + "/" + f)
                .collect(Collectors.toUnmodifiableSet());
    }
}
