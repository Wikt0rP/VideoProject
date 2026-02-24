package org.example.videoapi21.util;

import java.io.IOException;
import java.nio.file.*;

public class TestFileUtils {

    public static void deleteDirectory(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }

        try (var walk = Files.walk(dir)) {
            walk.sorted((a, b) -> b.compareTo(a))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            System.err.println("Failed to delete: " + path + " -> " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            System.err.println("Failed to walk directory: " + dir + " -> " + e.getMessage());
        }
    }
}
