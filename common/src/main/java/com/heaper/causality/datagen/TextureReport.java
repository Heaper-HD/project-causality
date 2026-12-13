package com.heaper.causality.datagen;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.block.MachineState;
import com.heaper.causality.client.appearance.*;
import com.heaper.causality.core.material.MaterialForm;
import com.heaper.causality.core.material.MaterialStack;
import com.heaper.causality.registry.ModBlocks;
import com.heaper.causality.registry.ModItems;
import com.heaper.causality.registry.ModMultiblocks;
import com.heaper.causality.registry.ModPorts;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class TextureReport {

    private static final Path TEXTURE_ROOT = DatagenPaths.resourceRoot()
            .resolve("assets/" + ProjectCausality.MODID + "/textures");
    private static final Path OUTPUT = DatagenPaths.art().resolve("missing_textures.txt");

    enum Kind { BASE, HABIT, OVERLAY, BLOCK }

    record Usage(Kind kind, String description, boolean tinted, int count) {
        Usage plus() { return new Usage(kind, description, tinted, count + 1); }
    }

    private TextureReport() {}

    public static void generate() {
        Map<Identifier, Usage> usages = new TreeMap<>(Comparator.comparing(Identifier::toString));

        collectItems(usages);
        collectCoverage(usages);
        collectBlocks(usages);

        write(render(usages));
    }

    private static void collectItems(Map<Identifier, Usage> usages) {
        for (MaterialStack stack : ModItems.all().keySet()) {
            for (ResolvedLayer layer : AppearanceRegistry.baked(stack.material()).layers(stack.form())) {
                Kind kind = kindOf(layer.texture());
                record(usages, layer.texture(), kind,
                        describe(layer.texture(), kind),
                        layer.tint() != 0xFFFFFF);
            }
        }
    }

    private static void collectCoverage(Map<Identifier, Usage> usages) {
        AppearanceRegistry.allSets().forEach((id, set) -> {
            for (MaterialForm form : set.forms())
                record(usages, TexturePaths.base(id, form), Kind.BASE, set.name(), true);
        });

        AppearanceRegistry.allHabits().forEach((id, habit) -> {
            for (MaterialForm form : habit.forms())
                record(usages, TexturePaths.base(id, form), Kind.HABIT, habit.name(), true);
        });

        AppearanceRegistry.allOverlays().forEach((overlayId, overlay) -> {
            for (Identifier silhouette : overlay.sets()) {
                TextureSet set = AppearanceRegistry.set(silhouette);
                if (set == null) continue;

                for (MaterialForm form : set.forms())
                    record(usages, TexturePaths.overlay(overlayId, silhouette, form),
                            Kind.OVERLAY, overlay.name(),
                            !(overlay.tint() instanceof LayerTint.None));
            }
        });
    }

    private static void collectBlocks(Map<Identifier, Usage> usages) {
        for (ModBlocks.ComponentKey key : ModBlocks.all().keySet()) {
            Appearance appearance = AppearanceRegistry.appearance(key.material());
            if (appearance == null) continue;

            record(usages, BlockTexturePaths.component(appearance.set(), key.type()),
                    Kind.BLOCK, "", true);
        }

        record(usages, BlockTexturePaths.casing(), Kind.BLOCK, "", true);

        for (ModPorts.ItemKey key : ModPorts.allItem().keySet())
            record(usages, BlockTexturePaths.itemPort(key.size(), key.direction()),
                    Kind.BLOCK, "", false);

        for (ModPorts.FluidKey key : ModPorts.allFluid().keySet())
            record(usages, BlockTexturePaths.fluidPort(key.spec().tier(), key.direction()),
                    Kind.BLOCK, "", false);

        for (var definition : ModMultiblocks.all().keySet())
            for (MachineState state : MachineState.values())
                record(usages, BlockTexturePaths.controllerFace(definition, state),
                        Kind.BLOCK, "", false);
    }

    private static void record(Map<Identifier, Usage> usages, Identifier texture,
                               Kind kind, String description, boolean tinted) {
        usages.merge(texture, new Usage(kind, description, tinted, 1), (a, b) -> a.plus());
    }

    private static Kind kindOf(Identifier texture) {
        String path = texture.getPath();
        if (path.startsWith("item/overlay/")) return Kind.OVERLAY;
        if (path.startsWith("block/")) return Kind.BLOCK;

        Identifier silhouette = segment(texture, 1);
        return silhouette != null && AppearanceRegistry.allHabits().containsKey(silhouette)
                ? Kind.HABIT
                : Kind.BASE;
    }

    private static String describe(Identifier texture, Kind kind) {
        return switch (kind) {
            case OVERLAY -> {
                Overlay overlay = lookup(segment(texture, 2), AppearanceRegistry.allOverlays());
                yield overlay == null ? "" : overlay.name();
            }
            case HABIT -> {
                Habit habit = lookup(segment(texture, 1), AppearanceRegistry.allHabits());
                yield habit == null ? "" : habit.name();
            }
            case BASE -> {
                TextureSet set = lookup(segment(texture, 1), AppearanceRegistry.allSets());
                yield set == null ? "" : set.name();
            }
            case BLOCK -> "";
        };
    }

    private static Identifier segment(Identifier texture, int index) {
        String[] parts = texture.getPath().split("/");
        return parts.length > index
                ? Identifier.fromNamespaceAndPath(texture.getNamespace(), parts[index])
                : null;
    }

    private static <T> T lookup(Identifier id, Map<Identifier, T> vocabulary) {
        return id == null ? null : vocabulary.get(id);
    }

    private static boolean ours(Identifier texture) {
        return texture.getNamespace().equals(ProjectCausality.MODID);
    }

    private static boolean exists(Identifier texture) {
        return Files.exists(TEXTURE_ROOT.resolve(texture.getPath() + ".png"));
    }

    private static String render(Map<Identifier, Usage> usages) {
        Map<Identifier, Usage> mine = usages.entrySet().stream()
                .filter(e -> ours(e.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        Map<Identifier, Usage> missing = mine.entrySet().stream()
                .filter(e -> !exists(e.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        StringBuilder out = new StringBuilder();
        out.append("MISSING TEXTURES\n")
                .append(mine.size() - missing.size()).append(" of ")
                .append(mine.size()).append(" present, ")
                .append(missing.size()).append(" to draw\n");

        for (Kind kind : Kind.values()) {
            List<Map.Entry<Identifier, Usage>> section = missing.entrySet().stream()
                    .filter(e -> e.getValue().kind() == kind)
                    .sorted(Comparator.<Map.Entry<Identifier, Usage>>comparingInt(
                                    e -> e.getValue().count()).reversed()
                            .thenComparing(e -> e.getKey().toString()))
                    .toList();

            if (section.isEmpty()) continue;

            out.append("\n\n== ").append(kind).append(" (").append(section.size()).append(")\n");
            if (kind != Kind.BLOCK)
                out.append("Greyscale unless marked FULL COLOUR. Tint multiplies.\n");

            for (Map.Entry<Identifier, Usage> entry : section) {
                Usage usage = entry.getValue();
                out.append("\n  ").append(entry.getKey().getPath()).append(".png\n")
                        .append("      used by ").append(usage.count())
                        .append(usage.count() == 1 ? " item" : " items");
                if (!usage.tinted()) out.append("    FULL COLOUR");
                out.append('\n');
                if (!usage.description().isBlank())
                    out.append("      ").append(usage.description()).append('\n');
            }
        }

        return out.toString();
    }

    private static void write(String report) {
        try {
            Files.createDirectories(OUTPUT.getParent());
            Files.writeString(OUTPUT, report);
            ProjectCausality.LOGGER.info("Wrote texture report to {}", OUTPUT.toAbsolutePath());
        } catch (IOException e) {
            throw new IllegalStateException("failed to write texture report", e);
        }
    }
}
