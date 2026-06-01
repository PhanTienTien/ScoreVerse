package com.scoreverse.media.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.stereotype.Component;

@Component
public class LocalFileObjectStorage implements ObjectStorage {

    private final Path root;

    public LocalFileObjectStorage(MediaStorageProperties properties) {
        this.root = Path.of(properties.getStorageRoot()).toAbsolutePath().normalize();
    }

    @Override
    public void store(String storageKey, InputStream inputStream, long contentLength, String contentType) {
        Path target = resolvePath(storageKey);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store object: " + storageKey, e);
        }
    }

    @Override
    public Path resolvePath(String storageKey) {
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return resolved;
    }

    @Override
    public boolean exists(String storageKey) {
        return Files.exists(resolvePath(storageKey));
    }

    @Override
    public long size(String storageKey) {
        try {
            return Files.size(resolvePath(storageKey));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read size for " + storageKey, e);
        }
    }

    @Override
    public InputStream open(String storageKey) {
        try {
            return Files.newInputStream(resolvePath(storageKey));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to open object: " + storageKey, e);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolvePath(storageKey));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to delete object: " + storageKey, e);
        }
    }
}
