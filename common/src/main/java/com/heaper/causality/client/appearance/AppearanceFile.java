package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;
import java.util.Optional;

public record AppearanceFile(Optional<String> schema, Map<Material, AppearanceEntry> materials) {
    public static final Codec<AppearanceFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("schema").forGetter(AppearanceFile::schema),
            Codec.unboundedMap(MaterialCodecs.MATERIAL, AppearanceEntry.CODEC).fieldOf("materials").forGetter(AppearanceFile::materials)
    ).apply(i, AppearanceFile::new));
}
