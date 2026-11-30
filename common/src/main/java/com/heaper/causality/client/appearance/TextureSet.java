package com.heaper.causality.client.appearance;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum TextureSet implements StringRepresentable {
    METALLIC("Wrought metal. One broad highlight, soft midtone, single shadow — worked and slightly uneven, never mirror-like."),
    CRYSTALLINE("Faceted and brittle. Flat value steps with hard edges between facets, no gradients. Silicon, sulfur, quartz."),
    CAST("Poured metal. Broken-up highlight, slightly lumpy silhouette, stippled midtone. Bronze, brass, pig iron."),
    ROUGH("Rock. No coherent highlight — scattered light and dark pixels, irregular outline. The eye shouldn't find a light source."),
    SHINY("Polished. Near-white specular band with almost no gradient, plus a bounce highlight on the shadow side.");

    private final String description;

    public static final Codec<TextureSet> CODEC =  StringRepresentable.fromEnum(TextureSet::values);

    TextureSet(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public String folder() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return folder();
    }
}
