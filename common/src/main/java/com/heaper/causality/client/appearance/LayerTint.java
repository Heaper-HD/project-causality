package com.heaper.causality.client.appearance;

import com.heaper.causality.core.material.Material;
import com.heaper.causality.core.material.MaterialCodecs;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.function.Function;

public sealed interface LayerTint {

    int UNTINTED = 0xFFFFFF;

    LayerTint OWN = new Own();
    LayerTint NONE = new None();

    Codec<LayerTint> STRING_FORM = Codec.STRING.comapFlatMap(
            s -> switch (s.toLowerCase(Locale.ROOT)) {
                case "own" -> DataResult.success(OWN);
                case "none" -> DataResult.success(NONE);
                default -> DataResult.error(() -> "not a simple tint: " + s);
            },
            t -> t.type().getSerializedName());

    Codec<LayerTint> OBJECT_FORM = Type.CODEC.dispatch(LayerTint::type, Type::codec);

    Codec<LayerTint> CODEC = Codec.either(STRING_FORM, OBJECT_FORM)
            .xmap(e -> e.map(Function.identity(), Function.identity()),
                    t -> (t instanceof Own || t instanceof None)
                            ? Either.left(t)
                            : Either.right(t));

    int resolve(Material owner);

    Type type();

    enum Type implements StringRepresentable {
        OWN("own", Own.CODEC),
        FIXED("fixed", Fixed.CODEC),
        FROM("from", From.CODEC),
        NONE("none", None.CODEC);

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends LayerTint> codec;

        Type(String name, MapCodec<? extends LayerTint> codec) {
            this.name = name;
            this.codec = codec;
        }

        public MapCodec<? extends LayerTint> codec() {
            return codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    record Own() implements LayerTint {
        public static final MapCodec<Own> CODEC = MapCodec.unit(Own::new);

        @Override
        public int resolve(Material owner) {
            return AppearanceRegistry.colorOf(owner);
        }

        @Override
        public Type type() {
            return Type.OWN;
        }
    }

    record Fixed(int rgb) implements LayerTint {
        public static final MapCodec<Fixed> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                HexCodec.CODEC.fieldOf("rgb").forGetter(Fixed::rgb)
        ).apply(i, Fixed::new));

        @Override
        public int resolve(Material owner) {
            return rgb;
        }

        @Override
        public Type type() {
            return Type.FIXED;
        }
    }

    record From(Material source) implements LayerTint {
        public static final MapCodec<From> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                MaterialCodecs.MATERIAL.fieldOf("source").forGetter(From::source)
        ).apply(i, From::new));

        @Override
        public int resolve(Material owner) {
            return AppearanceRegistry.colorOf(source);
        }

        @Override
        public Type type() {
            return Type.FROM;
        }
    }

    record None() implements LayerTint {
        public static final MapCodec<None> CODEC = MapCodec.unit(None::new);

        @Override
        public int resolve(Material owner) {
            return UNTINTED;
        }

        @Override
        public Type type() {
            return Type.NONE;
        }
    }
}
