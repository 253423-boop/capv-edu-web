package com.capvedu.storage;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;
import java.util.UUID;

public final class S3FileStorage implements FileStorage {
    private final S3Client client;
    private final String bucket;
    private final String prefix;

    public S3FileStorage(S3Client client, String bucket, String prefix) {
        this.client = client;
        this.bucket = bucket;
        this.prefix = prefix.endsWith("/") ? prefix : prefix + "/";
    }

    @Override
    public StoredFile save(String ownerKey, String filename, String contentType, long size, InputStream input) {
        String extension = extension(filename);
        String key = prefix + ownerKey + "/" + UUID.randomUUID() + (extension.isBlank() ? "" : "." + extension);
        client.putObject(PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .contentLength(size)
                .build(), RequestBody.fromInputStream(input, size));
        return new StoredFile(key, filename, contentType, size);
    }

    @Override
    public InputStream open(String storageKey) {
        return client.getObject(GetObjectRequest.builder()
                .bucket(bucket)
                .key(storageKey)
                .build());
    }

    @Override
    public void delete(String storageKey) {
        client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(storageKey)
                .build());
    }

    private String extension(String filename) {
        int index = filename == null ? -1 : filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).replaceAll("[^A-Za-z0-9]", "").toLowerCase();
    }
}
