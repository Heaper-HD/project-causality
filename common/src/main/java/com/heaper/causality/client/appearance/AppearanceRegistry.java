package com.heaper.causality.client.appearance;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.heaper.causality.ProjectCausality;
import com.heaper.causality.core.material.*;
import com.heaper.causality.core.material.composition.Composition;
import com.mojang.serialization.JsonOps;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.heaper.causality.client.appearance.TextureSet.*;

public final class AppearanceRegistry {
    private static final Map<Material, AppearanceEntry> ENTRIES = new HashMap<>();
    private static final Map<Material, Appearance> RESOLVED = new HashMap<>();
    private static final Map<Material, Appearance> BOOTSTRAPPED = new HashMap<>();

    private static final Appearance FALLBACK = new Appearance(ROUGH, 0xB0B0B0);

    private AppearanceRegistry() {}

    public static void load(Map<Material, AppearanceEntry> entries) {
        ENTRIES.clear();
        ENTRIES.putAll(entries);
        RESOLVED.clear();
    }

    public static Appearance get(Material material) {
        Appearance cached = RESOLVED.get(material);
        if (cached != null) return cached;

        Appearance derived = new Appearance(defaultSet(material), defaultColor(material));
        AppearanceEntry entry = ENTRIES.get(material);
        Appearance result = entry != null ? entry.applyTo(derived) : derived;

        RESOLVED.put(material, result);
        return result;
    }

    public static int colorOf(Material material) {
        return get(material).color();
    }

    private static TextureSet defaultSet(Material material) {
        return switch (material.composition()) {
            case Composition.Element e -> e.category().isMetal() ? METALLIC : ROUGH;
            case Composition.Mixture m -> metallic(m.fractions()) ? METALLIC : ROUGH;
            case Composition.Compound c -> ROUGH;
        };
    }

    private static boolean metallic(Map<Material, Double> fractions) {
        double metal = fractions.entrySet().stream()
                .filter(e -> e.getKey().composition() instanceof Composition.Element el
                && el.category().isMetal())
                .mapToDouble(Map.Entry::getValue)
                .sum();
        return metal >= 0.5;
    }

    private static int defaultColor(Material material) {
        return switch (material.composition()) {
            case Composition.Element e -> categoryColor(e.category());
            case Composition.Mixture m -> blend(m.fractions());
            case Composition.Compound c -> blend(compoundFractions(c));
        };
    }

    public static int categoryColor(ElementCategory category) {
        return switch (category) {
            case ALKALI_METAL -> 0xD8C8A0;
            case ALKALINE_EARTH_METAL -> 0xD0D0B8;
            case TRANSITION_METAL -> 0xC0C0C8;
            case POST_TRANSITION_METAL -> 0xA8B0B8;
            case LANTHANIDE -> 0xB8A8C8;
            case ACTINIDE -> 0xA0B890;
            case METALLOID -> 0x9098A0;
            case REACTIVE_NONMETAL -> 0xC8C0A0;
            case HALOGEN -> 0xB8C8A8;
            case NOBLE_GAS -> 0xB0C8D8;
            case UNKNOWN -> 0x909090;
        };
    }

    private static Map<Material, Double> compoundFractions(Composition.Compound c) {
        double total = c.parts().stream().mapToInt(Composition.Part::count).sum();
        Map<Material, Double> out = new LinkedHashMap<>();
        for (Composition.Part p : c.parts())
            out.merge(p.material(), p.count() / total, Double::sum);
        return out;
    }

    private static int blend(Map<Material, Double> fractions) {
        if (fractions.isEmpty()) return FALLBACK.color();

        double r = 0, g = 0, b = 0, total = 0;

        for (Map.Entry<Material, Double> entry : fractions.entrySet()) {
            int c = colorOf(entry.getKey());
            double weight = entry.getValue() * (0.25 + saturation(c));

            r += ((c >> 16) & 0xFF) * weight;
            g += ((c >> 8) & 0xFF) * weight;
            b += (c & 0xFF) * weight;
            total += weight;
        }

        if (total <= 0) return FALLBACK.color();

        return (clamp(r / total) << 16) | (clamp(g / total) << 8) | clamp(b / total);
    }

    private static double saturation(int rbg) {
        int r = (rbg >> 16) & 0xFF, g = (rbg >> 8) & 0xFF, b = rbg & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return max == 0 ? 0.0 : (max - min) / (double) max;
    }

    private static int clamp(double v) {
        return Math.clamp(Math.round(v), 0, 255);
    }
}
