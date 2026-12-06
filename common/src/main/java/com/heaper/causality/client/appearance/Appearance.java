package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialCodecs;
import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Appearance(
        Identifier set,
        Optional<Integer> color,
        Map<MaterialForm, Layer> base,
        Optional<Identifier> habit,
        List<Overlay.Ref> overlays) {

    public static final Codec<Appearance> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("set").forGetter(Appearance::set),
            HexCodec.CODEC.optionalFieldOf("color").forGetter(Appearance::color),
            Codec.unboundedMap(MaterialCodecs.FORM, Layer.CODEC).optionalFieldOf("exclusives", Map.of()).forGetter(Appearance::base),
            Identifier.CODEC.optionalFieldOf("habit").forGetter(Appearance::habit),
            Overlay.Ref.CODEC.listOf().optionalFieldOf("overlays", List.of()).forGetter(Appearance::overlays)
    ).apply(i, Appearance::new));

    public static final Codec<Map<Material, Appearance>> FILE =
            Codec.unboundedMap(MaterialCodecs.MATERIAL, CODEC)
            .fieldOf("materials")
            .codec();
}
