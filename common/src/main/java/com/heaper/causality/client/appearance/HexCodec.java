package com.heaper.causality.client.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Locale;

public class HexCodec {

    public static final Codec<Integer> CODEC = Codec.STRING.comapFlatMap(
            HexCodec::decodeHex,
            HexCodec::encodeHex);

    private static DataResult<Integer> decodeHex(String hex) {
        if (hex == null) {
            return DataResult.error(() -> "Hex color cannot be null");
        }

        String clean = hex.trim();
        if (clean.startsWith("#")) {
            clean = clean.substring(1);
        }

        if (clean.length() != 6) {
            return DataResult.error(() -> "Invalid hex color length");
        }

        try {
            return DataResult.success(Integer.parseUnsignedInt(clean, 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Invalid hex color format");
        }
    }

    private static String encodeHex(int hex) {
        return String.format(Locale.ROOT, "#%06X", hex & 0xFFFFFF);
    }
}
