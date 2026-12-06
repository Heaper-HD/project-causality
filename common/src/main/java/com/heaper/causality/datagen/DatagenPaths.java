package com.heaper.causality.datagen;

import com.heaper.causality.ProjectCausality;

import java.nio.file.Files;
import java.nio.file.Path;

public class DatagenPaths {

    private DatagenPaths() {}

    public static Path resourceRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            boolean build = Files.exists(dir.resolve("build.gradle"))
                    || Files.exists(dir.resolve("build.gradle.kts"));
            if (build && Files.isDirectory(dir.resolve("src/main/resources")))
                return dir.resolve("src/main/resources");
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "could not locate the module root from " + Path.of("").toAbsolutePath());
    }

    public static Path appearances() {
        return resourceRoot().resolve("assets/" + ProjectCausality.MODID + "/appearances");
    }

    public static Path art() {
        return resourceRoot().getParent().getParent().getParent().resolve("art");
    }
}
