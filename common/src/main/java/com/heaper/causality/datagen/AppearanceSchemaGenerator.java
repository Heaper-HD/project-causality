package com.heaper.causality.datagen;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.heaper.causality.ProjectCausality;
import com.heaper.causality.client.appearance.AppearanceRegistry;
import com.heaper.causality.client.appearance.BlendMode;
import com.heaper.causality.client.appearance.Habit;
import com.heaper.causality.client.appearance.TextureSet;
import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialForm;
import com.heaper.causality.core.material.MaterialRegistry;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class AppearanceSchemaGenerator {

    private static final Path OUTPUT = Path.of(
            "src/main/resources/assets/" + ProjectCausality.MODID
                + "/appearances/appearances.schema.json");

    private AppearanceSchemaGenerator() {}

    public static void generate() {
        write("materials", materialsSchema());
        write("sets", setsSchema());
        write("habits", habitsSchema());
        write("overlays", overlaysSchema());
    }

    private static JsonObject materialsSchema() {
        JsonObject materialProps = new JsonObject();
        for (Material m : MaterialRegistry.all())
            materialProps.add(m.id(), ref("appearance"));

        JsonObject materials = type("object");
        materials.add("properties", materialProps);
        materials.addProperty("additionalProperties", false);

        JsonObject props = new JsonObject();
        props.add("$schema", type("string"));
        props.add("materials", materials);

        JsonObject defs = new JsonObject();
        defs.add("materialRef", materialRef());
        defs.add("setRef", ids(AppearanceRegistry.allSets()));
        defs.add("habitRef", ids(AppearanceRegistry.allHabits()));
        defs.add("overlayRef", overlayRef());
        defs.add("layerTint", layerTint());
        defs.add("layer", layer());
        defs.add("appearance", appearance());

        JsonObject root = root("Project Causality material appearances");
        root.add("properties", props);
        root.add("required", array("materials"));
        root.add("$defs", defs);
        return root;
    }

    private static JsonObject appearance() {
        JsonObject color = type("string");
        color.addProperty("pattern", "^#[0-9A-Fa-f]{6}$");
        color.addProperty("description",
                "Base colour as #RRGGBB. Omit to derive it from the material's composition.");

        JsonObject set = ref("setRef");
        set.addProperty("description", "Which texture set this material's sprites come from.");

        JsonObject habit = ref("habitRef");
        habit.addProperty("description",
                "Crystal habit. Replaces the base layer for the forms the habit covers.");

        JsonObject overlays = type("array");
        overlays.add("items", ref("overlayRef"));
        overlays.addProperty("description", "Overlay layers, listed bottom to top.");

        JsonObject base = type("object");
        base.add("properties", formProps());
        base.addProperty("additionalProperties", false);
        base.addProperty("description",
                "Per-form base layer override. The texture is a full identifier, not a derived path.");

        JsonObject props = new JsonObject();
        props.add("set", set);
        props.add("color", color);
        props.add("habit", habit);
        props.add("overlays", overlays);
        props.add("base", base);

        JsonObject o = type("object");
        o.add("properties", props);
        o.add("required", array("set"));
        o.addProperty("additionalProperties", false);
        return o;
    }

    private static JsonObject overlayRef() {
        JsonObject id = ids(AppearanceRegistry.allOverlays());
        id.addProperty("description", "The overlay to apply.");

        JsonObject tint = ref("layerTint");
        tint.addProperty("description",
                "Overrides the overlay's own default tint. Inclusions use \"from\" to borrow another material's colour.");

        JsonObject props = new JsonObject();
        props.add("id", id);
        props.add("tint", tint);

        JsonObject o = type("object");
        o.add("properties", props);
        o.add("required", array("id"));
        o.addProperty("additionalProperties", false);
        return o;
    }

    private static JsonObject layer() {
        JsonObject texture = type("string");
        texture.addProperty("description",
                "Full texture identifier, e.g. project_causality:item/metallic.json/ingot");

        JsonObject props = new JsonObject();
        props.add("texture", texture);
        props.add("tint", ref("layerTint"));

        JsonObject o = type("object");
        o.add("properties", props);
        o.add("required", array("texture"));
        o.addProperty("additionalProperties", false);
        return o;
    }

    private static JsonObject layerTint() {
        JsonObject simple = type("string");
        simple.add("enum", array("own", "none"));
        simple.addProperty("description",
                "\"own\" tints with this material's colour, \"none\" leaves the sprite as drawn.");

        JsonObject kind = type("string");
        kind.add("enum", array("own", "none", "fixed", "from"));

        JsonObject rgb = type("string");
        rgb.addProperty("pattern", "^#[0-9A-Fa-f]{6}$");
        rgb.addProperty("description", "Used with \"fixed\".");

        JsonObject source = ref("materialRef");
        source.addProperty("description", "Used with \"from\": borrow this material's colour.");

        JsonObject objProps = new JsonObject();
        objProps.add("type", kind);
        objProps.add("rgb", rgb);
        objProps.add("source", source);

        JsonObject object = type("object");
        object.add("properties", objProps);
        object.add("required", array("type"));
        object.addProperty("additionalProperties", false);

        JsonArray oneOf = new JsonArray();
        oneOf.add(simple);
        oneOf.add(object);

        JsonObject o = new JsonObject();
        o.add("oneOf", oneOf);
        return o;
    }

    private static JsonObject setsSchema() {
        JsonObject forms = type("array");
        forms.add("items", formEnum());
        forms.addProperty("description",
                "Forms this set has art for. A form left out falls through to \"fallback\".");

        JsonObject fallback = ids(AppearanceRegistry.allSets());
        fallback.addProperty("description", "Set to use for forms this one doesn't cover.");

        JsonObject props = new JsonObject();
        props.add("$schema", type("string"));
        props.add("name", named("Display name, shown in tooling."));
        props.add("description", named("Free text for whoever reads this file next."));
        props.add("forms", forms);
        props.add("fallback", fallback);

        JsonObject root = root("Project Causality texture set");
        root.add("properties", props);
        root.add("required", array("forms"));
        root.addProperty("additionalProperties", false);
        return root;
    }

    private static JsonObject habitsSchema() {
        JsonObject forms = type("array");
        forms.add("items", formEnum());
        forms.addProperty("description",
                "Forms this habit applies to. Other forms keep the material's set.");

        JsonObject props = new JsonObject();
        props.add("$schema", type("string"));
        props.add("name", named("Display name, shown in tooling."));
        props.add("description", named("Free text for whoever reads this file next."));
        props.add("forms", forms);

        JsonObject root = root("Project Causality crystal habit");
        root.add("properties", props);
        root.add("required", array("forms"));
        root.addProperty("additionalProperties", false);
        return root;
    }

    private static JsonObject overlaysSchema() {
        JsonObject blend = type("string");
        JsonArray modes = new JsonArray();
        for (BlendMode mode : BlendMode.values()) modes.add(mode.getSerializedName());
        blend.add("enum", modes);
        blend.addProperty("description", "How this overlay combines with the layer below.");

        JsonObject sets = type("array");
        sets.add("items", ids(AppearanceRegistry.allSets()));
        sets.addProperty("description",
                "Silhouettes this overlay has art for. Materials on other silhouettes skip it.");

        JsonObject props = new JsonObject();
        props.add("$schema", type("string"));
        props.add("name", named("Display name, shown in tooling."));
        props.add("description", named("Free text for whoever reads this file next."));
        props.add("tint", ref("layerTint"));
        props.add("blend", blend);
        props.add("sets", sets);

        JsonObject defs = new JsonObject();
        defs.add("materialRef", materialRef());
        defs.add("layerTint", layerTint());

        JsonObject root = root("Project Causality overlay");
        root.add("properties", props);
        root.add("required", array("tint", "sets"));
        root.addProperty("additionalProperties", false);
        root.add("$defs", defs);
        return root;
    }

    private static JsonObject materialRef() {
        return enumOf(MaterialRegistry.all().stream().map(Material::id).sorted().toList());
    }

    private static JsonObject ids(Map<Identifier, ?> loaded) {
        return enumOf(loaded.keySet().stream().map(Identifier::toString).sorted().toList());
    }

    private static JsonObject formEnum() {
        JsonArray values = new JsonArray();
        for (MaterialForm form : MaterialForm.values()) values.add(form.name());

        JsonObject o = type("string");
        o.add("enum", values);
        return o;
    }

    private static JsonObject formProps() {
        JsonObject props = new JsonObject();
        for (MaterialForm form : MaterialForm.values())
            props.add(form.name(), ref("layer"));
        return props;
    }

    private static JsonObject enumOf(List<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) array.add(value);

        JsonObject o = type("string");
        o.add("enum", array);
        return o;
    }

    private static JsonObject named(String description) {
        JsonObject o = type("string");
        o.addProperty("description", description);
        return o;
    }

    private static JsonObject root(String title) {
        JsonObject o = type("object");
        o.addProperty("$schema", "https://json-schema.org/draft/2020-12/schema");
        o.addProperty("title", title);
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

    private static void write(String dir, JsonObject root) {
        Path output = DatagenPaths.resourceRoot()
                .resolve("assets/" + ProjectCausality.MODID + "/appearances/" + dir
                        + "/" + dir + ".schema.json");
        try {
            Files.createDirectories(output.getParent());
            Files.writeString(output,
                    new GsonBuilder().setPrettyPrinting().create().toJson(root));
            ProjectCausality.LOGGER.info("Wrote {} schema to {}", dir, output.toAbsolutePath());
        } catch (IOException e) {
            throw new IllegalStateException("failed to write " + dir + " schema", e);
        }
    }
}
