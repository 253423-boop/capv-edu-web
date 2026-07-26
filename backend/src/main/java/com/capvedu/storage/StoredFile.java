package com.capvedu.storage;

public record StoredFile(
        String storageKey,
        String originalName,
        String contentType,
        long size
) {}
