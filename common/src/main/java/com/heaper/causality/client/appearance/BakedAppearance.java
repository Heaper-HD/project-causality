package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.MaterialForm;

public record BakedAppearance(int color, ResolvedLayer[][] layers) {

    private static final ResolvedLayer[] NONE = new ResolvedLayer[0];

    public static final BakedAppearance MISSING = colorOnly(0xFFFFFF);

    public ResolvedLayer[] layers(MaterialForm form) {
        ResolvedLayer[] result = layers[form.ordinal()];
        return result == null ? NONE : result;
    }

    public static BakedAppearance colorOnly(int color) {
        return new BakedAppearance(color, new ResolvedLayer[MaterialForm.values().length][]);
    }
}
