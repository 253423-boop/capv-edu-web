package com.capvedu.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public final class LocalFileStorage implements FileStorage {
    private final Path root;

    public LocalFileStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public StoredFile save(String ownerKey, String filename, String contentType, long size, InputStream input) {
        try {
            Path ownerDirectory = root.resolve(ownerKey).normalize();
            ensureInsideRoot(ownerDirectory);
            Files.createDirectories(ownerDirectory);
            String extension = extension(filename);
            String generatedName = UUID.randomUUID() + (extension.isBlank() ? "" : "." + extension);
            Path target = ownerDirectory.resolve(generatedName).normalize();
            ensureInsideRoot(target);
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(root.relativize(target).toString().replace('\\', '/'), filename, contentType, size);
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible guardar el comprobante.", exception);
        }
    }

    @Override
    public InputStream open(String storageKey) {
        try {
            Path target = root.resolve(storageKey).normalize();
            ensureInsideRoot(target);
            return Files.newInputStream(target);
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible abrir el comprobante.", exception);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Path target = root.resolve(storageKey).normalize();
            ensureInsideRoot(target);
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible eliminar el comprobante.", exception);
        }
    }

    private void ensureInsideRoot(Path path) {
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Ruta de almacenamiento inválida.");
        }
    }

    private String extension(String filename) {
        int index = filename == null ? -1 : filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).replaceAll("[^A-Za-z0-9]", "").toLowerCase();
    }
}
