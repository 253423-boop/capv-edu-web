package com.capvedu.storage;

import java.io.InputStream;

public interface FileStorage {
    StoredFile save(String ownerKey, String filename, String contentType, long size, InputStream input);
    InputStream open(String storageKey);
    void delete(String storageKey);
}
