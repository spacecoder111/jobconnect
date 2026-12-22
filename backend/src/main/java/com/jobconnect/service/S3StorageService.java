package com.jobconnect.service;

import com.jobconnect.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.UUID;

public class S3StorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);
    private final S3Client s3Client;
    private final String bucket;

    public S3StorageService(S3Client s3Client, String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @Override
    public String store(byte[] content, String folder, String extension, String contentType) {
        String safeFolder = folder == null ? "files" : folder.replaceAll("[^a-zA-Z0-9_-]", "");
        String safeExt = extension == null ? "bin" : extension.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        String key = safeFolder + "/" + UUID.randomUUID() + "." + safeExt;

        try {
            PutObjectRequest req = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .build();
            s3Client.putObject(req, RequestBody.fromBytes(content));
            return key;
        } catch (Exception e) {
            log.error("Failed uploading object to S3/R2 bucket={}", bucket, e);
            throw ApiException.serviceUnavailable("Failed to upload file to cloud storage");
        }
    }

    @Override
    public byte[] load(String storageKey) {
        try {
            GetObjectRequest req = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(storageKey)
                    .build();
            return s3Client.getObjectAsBytes(req).asByteArray();
        } catch (NoSuchKeyException e) {
            throw ApiException.notFound("Stored file not found");
        } catch (Exception e) {
            log.error("Failed reading object {} from S3/R2", storageKey, e);
            throw ApiException.serviceUnavailable("Failed to load file from cloud storage");
        }
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) return;
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(storageKey).build());
        } catch (Exception e) {
            log.warn("Failed deleting object {} from S3/R2: {}", storageKey, e.getMessage());
        }
    }
}
