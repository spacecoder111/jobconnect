package com.jobconnect.service;

import com.jobconnect.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

public class LocalStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);
    private final Path rootDir;

    public LocalStorageService(String baseDir) {
        this.rootDir = Paths.get(baseDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize local upload directory: " + this.rootDir, e);
        }
    }

    @Override
    public String store(byte[] content, String folder, String extension, String contentType) {
        String safeFolder = sanitizeSegment(folder);
        String safeExt = sanitizeExtension(extension);
        String filename = UUID.randomUUID() + "." + safeExt;
        Path dir = rootDir.resolve(safeFolder).normalize();
        ensureInsideRoot(dir);
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(filename).normalize();
            ensureInsideRoot(target);
            Files.write(target, content);
            return safeFolder + "/" + filename;
        } catch (IOException e) {
            log.error("Failed storing file to local disk", e);
            throw ApiException.serviceUnavailable("Failed to store file on server");
        }
    }

    @Override
    public byte[] load(String storageKey) {
        Path target = resolveSafe(storageKey);
        if (!Files.exists(target)) {
            throw ApiException.notFound("Stored file not found");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException e) {
            log.error("Failed reading file {}", storageKey, e);
            throw ApiException.serviceUnavailable("Failed to read stored file");
        }
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) return;
        try {
            Path target = resolveSafe(storageKey);
            Files.deleteIfExists(target);
        } catch (Exception e) {
            log.warn("Failed deleting file {}: {}", storageKey, e.getMessage());
        }
    }

    private Path resolveSafe(String key) {
        if (key == null || key.contains("..")) {
            throw ApiException.badRequest("Invalid file path");
        }
        Path target = rootDir.resolve(key).normalize();
        ensureInsideRoot(target);
        return target;
    }

    private void ensureInsideRoot(Path candidate) {
        if (!candidate.startsWith(rootDir)) {
            throw ApiException.badRequest("Invalid storage path traversal attempt");
        }
    }

    private String sanitizeSegment(String segment) {
        String s = segment == null ? "files" : segment.replaceAll("[^a-zA-Z0-9_-]", "");
        return s.isBlank() ? "files" : s;
    }

    private String sanitizeExtension(String ext) {
        String s = ext == null ? "bin" : ext.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        return s.isBlank() ? "bin" : s;
    }
}
