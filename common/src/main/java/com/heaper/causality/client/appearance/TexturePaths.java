package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.MaterialForm;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public class TexturePaths {

    private TexturePaths() {}

    public static Identifier base(Identifier silhouette, MaterialForm form) {
        return Identifier.fromNamespaceAndPath(
                silhouette.getNamespace(),
                "item/" + silhouette.getPath() + "/" + form.name().toLowerCase(Locale.ROOT)
        );
    }

    public static Identifier overlay(Identifier overlay, Identifier silhouette, MaterialForm form) {
        return Identifier.fromNamespaceAndPath(
                overlay.getNamespace(),
                "item/overlay/" + overlay.getPath()
                + "/" + silhouette.getPath()
                + "/" + form.name().toLowerCase(Locale.ROOT)
        );
    }
}
