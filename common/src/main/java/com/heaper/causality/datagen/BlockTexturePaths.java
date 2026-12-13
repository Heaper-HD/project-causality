package com.heaper.causality.datagen;

import com.heaper.causality.ProjectCausality;
import com.heaper.causality.block.MachineState;
import com.heaper.causality.component.ComponentType;
import com.heaper.causality.multiblock.MultiblockDefinition;
import com.heaper.causality.port.FluidTier;
import com.heaper.causality.port.PortDirection;
import com.heaper.causality.port.PortSize;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public final class BlockTexturePaths {

    private BlockTexturePaths() {}

    public static Identifier casing() {
        return id("block/casing");
    }

    public static Identifier unformedBase() {
        return id("block/machine/unformed");
    }

    public static Identifier itemPort(PortSize tier, PortDirection direction) {
        return id("block/port/item/" + tier.prefix() + "_" + dir(direction));
    }

    public static Identifier fluidPort(FluidTier tier, PortDirection direction) {
        return id("block/port/fluid/" + tier.prefix() + "_" + dir(direction));
    }

    public static Identifier controllerFace(MultiblockDefinition definition, MachineState state) {
        return id("block/" + definition.frontTexture() + "_" + state.getSerializedName());
    }

    public static Identifier component(Identifier set, ComponentType type) {
        return Identifier.fromNamespaceAndPath(set.getNamespace(),
                "block/" + set.getPath() + "/" + type.id());
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ProjectCausality.MODID, path);
    }

    private static String dir(PortDirection direction) {
        return direction.name().toLowerCase(Locale.ROOT);
    }
}
