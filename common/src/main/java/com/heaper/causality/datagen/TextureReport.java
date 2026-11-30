package com.heaper.causality.datagen;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.block.MachineState;
import com.heaper.causality.client.appearance.*;
import com.heaper.causality.core.material.MaterialStack;
import com.heaper.causality.registry.ModBlocks;
import com.heaper.causality.registry.ModItems;
import com.heaper.causality.registry.ModMultiblocks;
import com.heaper.causality.registry.ModPorts;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class TextureReport {

    private static final Path MODULE_ROOT = moduleRoot();
    private static final Path TEXTURE_ROOT = MODULE_ROOT.resolve(
            "src/main/resources/assets/" + ProjectCausality.MODID + "/textures");
    private static final Path OUTPUT = MODULE_ROOT.getParent().resolve("art/missing_textures.txt");

    private static final Map<String, String> SETS = Arrays.stream(TextureSet.values())
            .collect(Collectors.toMap(TextureSet::folder, TextureSet::description));
    private static final Map<String, String> DECORATIONS = Arrays.stream(Decoration.values())
            .collect(Collectors.toMap(Decoration::id, Decoration::description));
    private static final Map<String, String> HABITS = Arrays.stream(Habit.values())
            .collect(Collectors.toMap(Habit::id, Habit::description));

    enum Kind { BASE, HABIT, INCLUSION, OVERLAY, BLOCK }

    record Usage(Kind kind, String description, boolean tinted, int count) {
        Usage plus() { return new Usage(kind, description, tinted, count + 1); }
    }

    private TextureReport() {}

    public static void generate() {
        Map<String, Usage> usages = new TreeMap<>();

        collectItems(usages);
        collectBlocks(usages);

        write(render(usages));
    }

    private static void collectItems(Map<String, Usage> usages) {
       for (MaterialStack stack : ModItems.all().keySet()) {
           for (Layer layer : AppearanceRegistry.get(stack.material()).layers(stack.form())) {
               Kind kind = kindOf(layer.texture());
               record(usages, "item/" + layer.texture(), kind,
                       describe(layer.texture(), kind),
                       !(layer.tint() instanceof LayerTint.None));
           }
       }
    }

    private static void collectBlocks(Map<String, Usage> usages) {
        for (ModBlocks.ComponentKey key : ModBlocks.all().keySet()) {
            Appearance appearance = AppearanceRegistry.get(key.material());
            record(usages,
                    "block/" + appearance.set().folder() + "/" + key.type().id(),
                    Kind.BLOCK, "", true);
        }

        for (TextureSet set : TextureSet.values())
            record(usages, "block/" + set.folder() + "/casing", Kind.BLOCK, "", true);

        for (ModPorts.ItemKey key : ModPorts.all().keySet())
            record(usages, "block/port/" + key.size().prefix() + "_"
                    + key.direction().name().toLowerCase(Locale.ROOT), Kind.BLOCK, "", false);

        for (ModPorts.FluidKey key : ModPorts.allFluid().keySet())
            record(usages, "block/port/" + key.spec().tier().prefix() + "_"
                    + key.direction().name().toLowerCase(Locale.ROOT), Kind.BLOCK, "", false);

        for (var definition : ModMultiblocks.all().keySet())
            for (MachineState state : MachineState.values())
                record(usages, "block/" + definition.frontTexture() + "_"
                        + state.getSerializedName(), Kind.BLOCK, "", false);
    }

    private static void record(Map<String, Usage> usages, String path,
                               Kind kind, String description, boolean tinted) {
        usages.merge(path, new Usage(kind, description, tinted, 1), (a, b) -> a.plus());
    }

    private static Kind kindOf(String texture) {
        if (texture.startsWith("overlay/")) return Kind.OVERLAY;
        if (texture.startsWith("inclusion/")) return Kind.INCLUSION;
        if (texture.startsWith("habit/")) return Kind.HABIT;
        return Kind.BASE;
    }

    private static String describe(String texture, Kind kind) {
        String[] parts = texture.split("/");
        return switch (kind) {
            case OVERLAY -> DECORATIONS.getOrDefault(parts[1], "");
            case HABIT -> HABITS.getOrDefault(parts[1], "");
            case INCLUSION -> "Characteristic inclusion, tinted by one of the material's constituents.";
            case BASE -> SETS.getOrDefault(parts[0], "");
            case BLOCK -> "";
        };
    }

    private static boolean exists(String path) {
        return Files.exists(TEXTURE_ROOT.resolve(path + ".png"));
    }

    private static String render(Map<String, Usage> usages) {
        Map<String, Usage> missing = usages.entrySet().stream()
                .filter(e -> !exists(e.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        StringBuilder out = new StringBuilder();
        out.append("MISSING TEXTURES\n")
                .append(usages.size() - missing.size()).append(" of ")
                .append(usages.size()).append(" present, ")
                .append(missing.size()).append(" to draw\n");

        for (Kind kind : Kind.values()) {
            List<Map.Entry<String, Usage>> section = missing.entrySet().stream()
                    .filter(e -> e.getValue().kind() == kind)
                    .sorted(Comparator.<Map.Entry<String, Usage>>comparingInt(
                            e -> e.getValue().count()).reversed())
                    .toList();

            if (section.isEmpty()) continue;

            out.append("\n\n== ").append(kind).append(" (").append(section.size()).append(")\n");
            if (kind != Kind.BLOCK)
                out.append("Greyscale unless marked FULL COLOUR. Tint multiplies.\n");

            for (Map.Entry<String, Usage> entry : section) {
                Usage usage = entry.getValue();
                out.append("\n  ").append(entry.getKey()).append(".png\n")
                        .append("      used by ").append(usage.count())
                        .append(usage.count == 1 ? " item" : " items");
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

    private static Path moduleRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            boolean hasBuildFile = Files.exists(dir.resolve("build.gradle"))
                    || Files.exists(dir.resolve("build.gradle.kts"));
            if (hasBuildFile && Files.isDirectory(dir.resolve("src/main/resources")))
                return dir;
            dir = dir.getParent();
        }
        throw new IllegalStateException("could not locate the module root from "
                + Path.of("").toAbsolutePath());
    }
}
