package ood.assignment.classes;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Keeps the outer and nested NetBeans projects' class records in sync. */
public final class ClassFileStore {
    private ClassFileStore() { }

    private static List<Path> targets(Path file) {
        Path directory = file.toAbsolutePath().normalize().getParent();
        Path parent = directory.getParent();
        if (parent != null && directory.getFileName().equals(parent.getFileName())
                && Files.isRegularFile(directory.resolve("build.xml"))
                && Files.isRegularFile(parent.resolve("build.xml"))) {
            directory = parent;
        }
        Path primary = directory.resolve("classes.txt");
        Path nested = directory.resolve(directory.getFileName()).resolve("classes.txt");
        return Files.isRegularFile(nested.getParent().resolve("build.xml"))
                ? List.of(primary, nested) : List.of(primary);
    }

    public static synchronized List<String> read(Path file) throws IOException {
        List<Path> paths = targets(file);
        Map<String, String> records = new LinkedHashMap<>();
        for (Path path : paths) {
            if (!Files.exists(path)) continue;
            for (String line : Files.readAllLines(path)) {
                if (line.isBlank()) continue;
                String id = line.split(",", 2)[0].strip().toUpperCase(Locale.ROOT);
                // Existing outer-project records are authoritative on an ID conflict.
                records.putIfAbsent(id, line);
            }
        }
        return new ArrayList<>(records.values());
    }

    public static synchronized void write(Path file, List<String> records) throws IOException {
        List<Path> paths = targets(file);
        Map<Path, byte[]> originals = new LinkedHashMap<>();
        Map<Path, Path> pending = new LinkedHashMap<>();
        List<Path> replaced = new ArrayList<>();
        try {
            // Stage both files before changing either one.
            for (Path path : paths) {
                if (Files.exists(path) && !Files.isRegularFile(path)) {
                    throw new IOException("Class data is not a regular file: " + path);
                }
                originals.put(path, Files.exists(path) ? Files.readAllBytes(path) : null);
                Path temp = Files.createTempFile(path.getParent(), "classes-", ".tmp");
                pending.put(path, temp);
                Files.write(temp, records);
            }
            for (Path path : paths) {
                replace(pending.get(path), path);
                replaced.add(path);
            }
        } catch (IOException failure) {
            for (Path path : replaced) {
                try {
                    byte[] original = originals.get(path);
                    if (original == null) Files.deleteIfExists(path);
                    else {
                        Path rollback = Files.createTempFile(path.getParent(), "classes-rollback-", ".tmp");
                        try {
                            Files.write(rollback, original);
                            replace(rollback, path);
                        } finally {
                            Files.deleteIfExists(rollback);
                        }
                    }
                } catch (IOException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            throw failure;
        } finally {
            for (Path temp : pending.values()) Files.deleteIfExists(temp);
        }
    }

    private static void replace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
