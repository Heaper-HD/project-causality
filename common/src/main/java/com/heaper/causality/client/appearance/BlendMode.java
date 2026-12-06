package com.heaper.causality.client.appearance;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum BlendMode implements StringRepresentable {
    ALPHA,
    MULTIPLY,
    SCREEN;

    public static final Codec<BlendMode> CODEC = StringRepresentable.fromEnum(BlendMode::values);

    @Override
    public String getSerializedName() {
        return this.toString().toLowerCase(Locale.ROOT);
    }
}
