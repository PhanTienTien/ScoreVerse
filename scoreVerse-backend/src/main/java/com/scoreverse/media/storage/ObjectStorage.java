package com.scoreverse.media.storage;

import java.io.InputStream;
import java.nio.file.Path;

public interface ObjectStorage {

    void store(String storageKey, InputStream inputStream, long contentLength, String contentType);

    Path resolvePath(String storageKey);

    boolean exists(String storageKey);

    long size(String storageKey);

    InputStream open(String storageKey);

    void delete(String storageKey);
}
