package com.jobconnect.service;

public interface StorageService {
    /**
     * Store bytes under a safe generated object key (e.g. "resumes/uuid.pdf").
     * Returns the stored key/path.
     */
    String store(byte[] content, String folder, String extension, String contentType);

    /**
     * Retrieve raw bytes by stored object key.
     */
    byte[] load(String storageKey);

    /**
     * Delete object if present.
     */
    void delete(String storageKey);
}
