package com.photography.rental.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class RuntimePathResolver {

    private RuntimePathResolver() {
    }

    public static Path resolve(String configuredPath) {
        Path configured = Paths.get(configuredPath);
        if (configured.isAbsolute()) {
            return configured.normalize();
        }

        Path workingDirectory = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        Path resolved = workingDirectory.resolve(configured).normalize();

        if (!Files.exists(resolved) && configured.startsWith("../")) {
            Path projectRootCandidate = workingDirectory
                    .resolve(configured.subpath(1, configured.getNameCount()))
                    .normalize();
            if (Files.exists(projectRootCandidate)) {
                return projectRootCandidate;
            }
        }

        return resolved;
    }
}
