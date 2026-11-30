package com.heaper.causality.datagen;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.heaper.causality.ProjectCausality;
import com.heaper.causality.client.appearance.Decoration;
import com.heaper.causality.client.appearance.Habit;
import com.heaper.causality.client.appearance.TextureSet;
import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialRegistry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

public class AppearanceSchemaGenerator {

    private static final Path OUTPUT = Path.of(
            "src/main/resources/assets/" + ProjectCausality.MODID
                + "/appearances/appearances.schema.json");

    private AppearanceSchemaGenerator() {}

    public static void generate() {
        JsonObject root = type("object");
        root.addProperty("$schema", "https://json-schema.org/draft/2020-12/schema");
        root.addProperty("title", "Project Causality material appearances");
        root.addProperty("additionalProperties", false);

        JsonObject materialProps = new JsonObject();
        for (Material m : MaterialRegistry.all())
            materialProps.add(m.id(), ref("appearance"));

        JsonObject materials = type("object");
        materials.add("properties", materialProps);
        materials.addProperty("additionalProperties", false);

        JsonObject props = new JsonObject();
        props.add("$schema", type("string"));
        props.add("materials", materials);

        root.add("properties", props);
        materials.addProperty("additionalProperties", false);

        JsonObject defs = new JsonObject();
        defs.add("materialRef", materialRef());
        defs.add("textureSet", documented(TextureSet.values(),
                TextureSet::getSerializedName, TextureSet::description));
        defs.add("habit", documented(Habit.values(),
                Habit::getSerializedName, Habit::description));
        defs.add("decoration", documented(Decoration.values(),
                Decoration::getSerializedName, Decoration::description));
        defs.add("inclusion", inclusion());
        defs.add("appearance", appearance());
        root.add("$defs", defs);

        write (root);
    }

    private static JsonObject appearance() {
        JsonObject color = type("string");
        color.addProperty("pattern", "^#[0-9A-Fa-f]{6}$");
        color.addProperty("description", "Base colour as #RRGGBB. Tint multiplies, so it can darken the sprite");

        JsonObject decorations = type("array");
        decorations.add("items", ref("decoration"));

        JsonObject props = new JsonObject();
        props.add("set", ref("textureSet"));
        props.add("color", color);
        props.add("habit", ref("habit"));
        props.add("inclusion", ref("inclusion"));
        props.add("decorations", decorations);
        props.add("exclusives", type("object"));

        JsonObject o = type("object");
        o.add("properties", props);
        o.addProperty("additionalProperties", false);
        return o;
    }

    private static JsonObject inclusion() {
        JsonObject families = type("array");
        families.add("items", type("string"));

        JsonObject props = new JsonObject();
        props.add("sprite", type("string"));
        props.add("source", ref("materialRef"));
        props.add("families", families);

        JsonObject o = type("object");
        o.add("properties", props);
        o.add("required", array("sprite", "source", "families"));
        o.addProperty("additionalProperties", false);
        return o;
    }

    private static JsonObject materialRef() {
        JsonArray ids = new JsonArray();
        for (Material m : MaterialRegistry.all()) ids.add(m.id());

        JsonObject o = type("string");
        o.add("enum", ids);
        return o;
    }

    private static <E> JsonObject documented(E[] values,
                                             Function<E, String> id,
                                             Function<E, String> description) {
        JsonArray oneOf = new JsonArray();
        for (E value : values) {
            JsonObject entry = new JsonObject();
            entry.addProperty("const", id.apply(value));
            entry.addProperty("description", description.apply(value));
            oneOf.add(entry);
        }

        JsonObject o = new JsonObject();
        o.add("oneOf", oneOf);
        return o;
    }

    private static JsonObject type(String t) {
        JsonObject o = new JsonObject();
        o.addProperty("type", t);
        return o;
    }

    private static JsonObject ref(String def) {
        JsonObject o = new JsonObject();
        o.addProperty("$ref", "#/$defs/" + def);
        return o;
    }

    private static JsonArray array(String... values) {
        JsonArray a = new JsonArray();
        for (String v : values) a.add(v);
        return a;
    }

    private static void write(JsonObject root) {
        try {
            Files.createDirectories(OUTPUT.getParent());
            Files.writeString(OUTPUT, new GsonBuilder().setPrettyPrinting().create().toJson(root));
            ProjectCausality.LOGGER.info("Wrote appearance schema to {}", OUTPUT.toAbsolutePath());
        } catch (IOException e) {
            throw new IllegalStateException("failed to write appearance schema", e);
        }
    }
}
