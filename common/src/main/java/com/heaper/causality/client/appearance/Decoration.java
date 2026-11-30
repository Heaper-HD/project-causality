package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.MaterialForm;
import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static com.heaper.causality.core.material.MaterialForm.*;

public enum Decoration implements StringRepresentable {
    RUST("Orange-brown iron corrosion. Blooms and streaks spreading from edges. Keep under ~30% coverage.", new LayerTint.Fixed(0x8C4A21), "chunk", "grit", "ingot", "plate"),
    PATINA("Copper verdigris. Creeps in from edges and recesses, thickest where water would sit.", new LayerTint.Fixed(0x4FA88B), "ingot", "plate"),
    TARNISH("Dark silver film. Heaviest in recesses, thin and uneven on raised faces.", new LayerTint.Fixed(0x3A3038), "ingot", "plate"),
    DULL_OXIDE("Pale matte haze. No texture — it flattens the highlight rather than adding detail. Low opacity.", new LayerTint.Fixed(0xB8BCBE), "ingot", "plate"),
    MILL_SCALE("Blue-black flaking from hot working. Irregular patches with hard edges.", new LayerTint.Fixed(0x2A2E38), "ingot", "plate"),
    PITTED("Small dark corrosion pits, scattered and varied in size. Sparse.", new LayerTint.Fixed(0x000000), "ingot", "plate", "rod"),

    WET("Specular highlights and a darkened lower edge. Full colour — drawn as-is, not tinted.", LayerTint.NONE, "chunk", "grit"),
    DUSTY("Pale fine coating, settling heaviest in hollows and flat upper surfaces.", new LayerTint.Fixed(0xC9BFAE), "chunk", "grit"),
    CRACKED("Hairline fractures — thin branching dark lines. Very sparse.", new LayerTint.Fixed(0x000000), "chunk", "crystal"),
    EFFLORESCENT("White salt bloom crusting out of the surface in patches.", new LayerTint.Fixed(0xE8E4D8), "chunk", "grit", "waste"),

    MACHINED("Fine concentric or linear tool marks. Very low opacity — a texture, not a feature.", new LayerTint.Fixed(0xFFFFFF), "rod", "gear", "fastener", "ring"),
    OILED("Dark greasy sheen pooling in recesses and around moving parts.", new LayerTint.Fixed(0x6B5A2E), "rod", "gear", "fastener"),
    WORN("Polished contact areas, slightly darker and smoother than their surroundings. Low opacity.", new LayerTint.Fixed(0x000000), "gear", "rod", "plate", "ring"),
    GRAINED("Faint mottling showing crystal grain structure. Very low opacity.", new LayerTint.Fixed(0x000000), "ingot", "plate"),
    LAMINATED("Edge banding showing rolled layers. Plate edges only.", new LayerTint.Fixed(0xFFFFFF), "plate"),

    CLUMPED("Small aggregated lumps breaking up an otherwise even powder.", new LayerTint.Fixed(0x000000), "dust", "grit"),
    HYGROSCOPIC("Damp clumping with a slight sheen. Full colour — drawn as-is, not tinted.", LayerTint.NONE, "dust"),

    VITREOUS("Glassy sheen with sharp conchoidal highlights. Full colour — drawn as-is, not tinted.", LayerTint.NONE, "waste", "crystal"),
    SOOTED("Matte black carbon deposit, heaviest in hollows.", new LayerTint.Fixed(0x1C1A18), "waste", "ingot"),

    IRIDESCENT("Oil-slick rainbow film. Full colour — drawn as-is, not tinted.", LayerTint.NONE, "ingot", "crystal", "chunk"),
    FROSTED("Pale rime gathering on edges and corners.", new LayerTint.Fixed(0xD8ECF5), "ingot", "chunk"),
    ANODIZED("Saturated even colour film. Full colour — drawn as-is, not tinted.", LayerTint.NONE, "plate");

    private final String description;
    private final LayerTint tint;
    private final Set<String> families;

    public static final Codec<Decoration> CODEC = StringRepresentable.fromEnum(Decoration::values);

    Decoration(String description, LayerTint tint, String... families) {
        this.description = description;
        this.tint = tint;
        this.families = Set.of(families);
    }

    public boolean appliesTo(MaterialForm form) {
        return families.contains(form.family());
    }

    public Set<String> families() {
        return families;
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

    public Layer layerFor(String silhouette, MaterialForm form) {
        return new Layer("overlay/" + id() + "/" + silhouette + "/" + form.family(), tint);
    }
}
