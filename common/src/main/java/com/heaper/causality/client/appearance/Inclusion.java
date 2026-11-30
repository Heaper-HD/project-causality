package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialCodecs;
import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public record Inclusion(String sprite, Material source, Set<String> families) {

    public static final Codec<Inclusion> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.STRING.fieldOf("sprite").forGetter(Inclusion::sprite),
                    MaterialCodecs.MATERIAL.fieldOf("source").forGetter(Inclusion::source),
                    Codec.STRING.listOf().xmap(Set::copyOf, List::copyOf)
                            .fieldOf("families")
                            .forGetter(Inclusion::families))
            .apply(i, Inclusion::new));

    public Inclusion {
        families = Set.copyOf(families);
    }

    public static Inclusion of(String sprite, Material source, String... families) {
        return new Inclusion(sprite, source, Set.of(families));
    }

    public boolean appliesTo(MaterialForm form) {
        return families.contains(form.family());
    }

    public Layer layerFor(String silhouette, MaterialForm form) {
        return new Layer("inclusion/" + sprite + "/" + silhouette + "/" + form.family(),
                new LayerTint.From(source));
    }
}
