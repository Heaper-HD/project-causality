package com.heaper.causality.client.appearance;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.core.material.*;
import com.heaper.causality.core.material.composition.Composition;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public final class AppearanceRegistry {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectCausality.LOGGER.getName() + ".AppearanceRegistry");

    private static final Map<Identifier, TextureSet> SETS = new HashMap<>();
    private static final Map<Identifier, Habit> HABITS = new HashMap<>();
    private static final Map<Identifier, Overlay> OVERLAYS = new HashMap<>();
    private static final Map<Material, Appearance> ENTRIES = new HashMap<>();

    private static volatile boolean loaded = false;
    private static volatile Map<Material, BakedAppearance> bakedAppearances = Map.of();

    private AppearanceRegistry() {}

    public static synchronized void invalidate() {
        loaded = false;
    }

    public static BakedAppearance baked(Material material) {
        if (!loaded) ensureLoaded();
        BakedAppearance result = bakedAppearances.get(material);
        return result == null ? BakedAppearance.MISSING : result;
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        AppearanceLoader.loadAll(Minecraft.getInstance().getResourceManager());
    }

    public static void loadSets(Map<Identifier, TextureSet> load) {
        SETS.clear();
        SETS.putAll(load);
    }

    public static void loadHabits(Map<Identifier, Habit> load) {
        HABITS.clear();
        HABITS.putAll(load);
    }

    public static void loadOverlays(Map<Identifier, Overlay> load) {
        OVERLAYS.clear();
        OVERLAYS.putAll(load);
    }

    public static void loadEntries(Map<Material, Appearance> load) {
        ENTRIES.clear();
        ENTRIES.putAll(load);
    }

    public static Appearance appearance(Material material) {
        ensureLoaded();
        return ENTRIES.get(material);
    }

    public static int color(Material material) {
        return baked(material).color();
    }

    public static TextureSet set(Identifier id) { return SETS.get(id); }
    public static Habit habit(Identifier id) { return HABITS.get(id); }
    public static Overlay overlay(Identifier id) { return OVERLAYS.get(id); }

    public static Map<Identifier, TextureSet> allSets() {
        ensureLoaded();
        return Collections.unmodifiableMap(SETS);
    }

    public static Map<Identifier, Habit> allHabits() {
        ensureLoaded();
        return Collections.unmodifiableMap(HABITS);
    }

    public static Map<Identifier, Overlay> allOverlays() {
        ensureLoaded();
        return Collections.unmodifiableMap(OVERLAYS);
    }

    public static List<Material> bake() {
        Map<Material, BakedAppearance> out = new HashMap<>();
        Map<Material, Integer> memo = new HashMap<>();
        List<Material> undeclared = new ArrayList<>();

        for (Material material : MaterialRegistry.all()) {
            Appearance entry = ENTRIES.get(material);

            if (entry == null) {
                undeclared.add(material);
                out.put(material, BakedAppearance.colorOnly(resolveColor(material, memo)));
                continue;
            }

            out.put(material, bake(material, entry, memo));
        }

        if (!undeclared.isEmpty())
            LOGGER.error("No appearance declared for {} material(s): {}", undeclared.size(), undeclared);

        LOGGER.info("baking appearances: {} sets, {} entries", SETS.size(), ENTRIES.size());

        bakedAppearances = Map.copyOf(out);
        loaded = true;
        return undeclared;
    }

    private static BakedAppearance bake(Material material, Appearance entry, Map<Material, Integer> memo) {
        int color = resolveColor(material, memo);
        Identifier habitId = entry.habit().orElse(null);

        ResolvedLayer[][] layers = new ResolvedLayer[MaterialForm.values().length][];
        for (MaterialForm form : MaterialForm.values())
            layers[form.ordinal()] = bakeForm(material, entry, entry.set(), habitId, form, memo);

        return new BakedAppearance(color, layers);
    }

    private static ResolvedLayer[] bakeForm(Material material, Appearance entry,
                                            Identifier setId, Identifier habitId,
                                            MaterialForm form, Map<Material, Integer> memo) {

        List<ResolvedLayer> out = new ArrayList<>(3);
        Identifier silhouette;

        Layer override = entry.base().get(form);
        Habit habit = habitId == null ? null : HABITS.get(habitId);

        if (override != null) {
            silhouette = habit != null && habit.forms().contains(form) ? habitId : setId;
            out.add(new ResolvedLayer(override.texture(),
                    resolveTint(override.tint(), material, memo),
                    BlendMode.ALPHA));
        } else if (habit != null && habit.forms().contains(form)) {
            silhouette = habitId;
            out.add(new ResolvedLayer(TexturePaths.base(habitId, form),
                    resolveColor(material, memo), BlendMode.ALPHA));
        } else {
            silhouette = coveringSet(setId, form);
            if (silhouette == null) return new ResolvedLayer[0];
            out.add(new ResolvedLayer(TexturePaths.base(silhouette, form),
                    resolveColor(material, memo), BlendMode.ALPHA));
        }

        for (Overlay.Ref ref : entry.overlays()) {
            Overlay overlay = OVERLAYS.get(ref.id());
            if (overlay == null || !overlay.sets().contains(silhouette)) continue;

            out.add(new ResolvedLayer(
                    TexturePaths.overlay(ref.id(), silhouette, form),
                    resolveTint(ref.tint().orElse(overlay.tint()), material, memo),
                    overlay.blend()));
        }

        return out.toArray(new ResolvedLayer[0]);
    }

    private static Identifier coveringSet(Identifier id, MaterialForm form) {
        Set<Identifier> seen = new HashSet<>();
        Identifier current = id;

        while (current != null && seen.add(current)) {
            TextureSet set = SETS.get(current);
            if (set == null) return null;
            if (set.forms().contains(form)) return current;
            current = set.fallback().orElse(null);
        }
        return null;
    }

    private static final Integer PENDING = Integer.MIN_VALUE;

    private static int resolveColor(Material material, Map<Material, Integer> memo) {
        Integer cached = memo.get(material);
        if (cached != null) {
            if (cached.equals(PENDING))
                throw new IllegalStateException("Colour cycle at " + material);
            return cached;
        }

        memo.put(material, PENDING);

        Appearance entry = ENTRIES.get(material);
        int result = entry != null && entry.color().isPresent()
                ? entry.color().get()
                : defaultColor(material, memo);

        memo.put(material, result);
        return result;
    }

    private static int resolveTint(LayerTint tint, Material material, Map<Material, Integer> memo) {
        return switch (tint) {
            case LayerTint.None ignored      -> 0xFFFFFF;
            case LayerTint.Own ignored       -> resolveColor(material, memo);
            case LayerTint.Fixed fixed       -> fixed.rgb();
            case LayerTint.From from         -> resolveColor(from.source(), memo);
        };
    }

    private static int defaultColor(Material material, Map<Material, Integer> memo) {
        return switch (material.composition()) {
            case Composition.Element e -> categoryColor(e.category());
            case Composition.Mixture m -> blend(m.fractions(), memo);
            case Composition.Compound c -> blend(compoundFractions(c), memo);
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

    private static int blend(Map<Material, Double> fractions, Map<Material, Integer> memo) {
        if (fractions.isEmpty()) return 0xB0B0B0;

        double r = 0, g = 0, b = 0, total = 0;

        for (Map.Entry<Material, Double> entry : fractions.entrySet()) {
            int c = resolveColor(entry.getKey(), memo);
            double weight = entry.getValue() * (0.25 + saturation(c));

            r += ((c >> 16) & 0xFF) * weight;
            g += ((c >> 8) & 0xFF) * weight;
            b += (c & 0xFF) * weight;
            total += weight;
        }

        if (total <= 0) return 0xB0B0B0;
        return (clamp(r / total) << 16) | (clamp(g / total) << 8) | clamp(b / total);
    }

    private static double saturation(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return max == 0 ? 0.0 : (max - min) / (double) max;
    }

    private static int clamp(double v) {
        return Math.clamp(Math.round(v), 0, 255);
    }
}
