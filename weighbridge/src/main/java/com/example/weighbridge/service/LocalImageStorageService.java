
package com.example.weighbridge.service;

import com.example.weighbridge.util.WeighmentImageTypeValidator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class LocalImageStorageService {

    private static final int MAX_IMAGE_SIZE = 10 * 1024 * 1024;

    private static final String KEY_PATTERN =
            "sites/[1-9][0-9]*/transactions/[1-9][0-9]*/"
            + "(FirstWeightImage[12]|SecondWeightImage[12]"
            + "|GrossCamera[1-9][0-9]{0,2}"
            + "|TareCamera[1-9][0-9]{0,2})/"
            + "[a-f0-9]{64}\\.(jpg|png)";

    private final Path storageRoot;

    public LocalImageStorageService(
            @Value("${app.storage.local.path:}") String root) {

        this.storageRoot = root.isBlank()
                ? null
                : Path.of(root).toAbsolutePath().normalize();
    }

    public String uploadImage(
            Long siteId,
            Integer transactionId,
            String imageType,
            byte[] imageBytes,
            String contentType,
            String checksum) {

        if (siteId == null || siteId <= 0
                || transactionId == null || transactionId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid site or transaction ID");
        }

        if (!WeighmentImageTypeValidator.isValid(imageType)) {
            throw new IllegalArgumentException("Invalid image type");
        }

        if (!"image/jpeg".equals(contentType)
                && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException(
                    "Unsupported image content type");
        }

        if (imageBytes == null || imageBytes.length == 0
                || imageBytes.length > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("Invalid image size");
        }

        if (checksum == null
                || !checksum.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException("Invalid checksum");
        }

        checksum = checksum.toLowerCase(Locale.ROOT);

        if (!calculateChecksum(imageBytes).equals(checksum)) {
            throw new IllegalArgumentException("Checksum mismatch");
        }

        String extension = "image/png".equals(contentType)
                ? ".png" : ".jpg";

        String storageKey =
                "sites/" + siteId
                + "/transactions/" + transactionId
                + "/" + imageType
                + "/" + checksum + extension;

        Path target = resolveStoragePath(storageKey);
        Path temporaryFile = null;

        try {
            verifyStorageRoot();

            Path parent = target.getParent();
            Path current = storageRoot;

            for (Path part : storageRoot.relativize(parent)) {
                current = current.resolve(part);

                try {
                    Files.createDirectory(current);
                } catch (FileAlreadyExistsException ignored) {
                    // Existing directories are validated below.
                }

                if (!Files.isDirectory(
                        current, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Unsafe storage directory");
                }
            }

            if (Files.isSymbolicLink(target)) {
                throw new IOException("Unsafe image path");
            }

            temporaryFile = Files.createTempFile(
                    parent, ".upload-", ".tmp");

            Files.write(temporaryFile, imageBytes);

            Files.move(
                    temporaryFile,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);

            return storageKey;

        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save image to local storage", ex);

        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ignored) {
                    // Temporary file cleanup can be retried later.
                }
            }
        }
    }

    public byte[] downloadImage(String storageKey) {

        Path target = resolveStoragePath(storageKey);

        try {
            verifyStorageRoot();

            Path current = storageRoot;

            for (Path part : storageRoot.relativize(target)) {
                current = current.resolve(part);

                if (Files.isSymbolicLink(current)) {
                    throw new IOException("Unsafe image path");
                }
            }

            if (!Files.isRegularFile(
                    target, LinkOption.NOFOLLOW_LINKS)) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Image file not found");
            }

            byte[] bytes;

            try (InputStream input = Files.newInputStream(
                    target, LinkOption.NOFOLLOW_LINKS)) {

                bytes = input.readNBytes(MAX_IMAGE_SIZE + 1);
            }

            if (bytes.length == 0
                    || bytes.length > MAX_IMAGE_SIZE) {

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Invalid stored image size");
            }

            String filename = target.getFileName().toString();
            String expectedChecksum = filename.substring(0, 64);

            if (!calculateChecksum(bytes).equals(expectedChecksum)) {

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Stored image checksum mismatch");
            }

            return bytes;

        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read local image", ex);
        }
    }

    private Path resolveStoragePath(String storageKey) {

        if (storageRoot == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Local image storage is not configured");
        }

        if (storageKey == null
                || !storageKey.matches(KEY_PATTERN)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid image storage reference");
        }

        Path target = storageRoot.resolve(storageKey).normalize();

        if (!target.startsWith(storageRoot)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid image storage path");
        }

        return target;
    }

    private void verifyStorageRoot() throws IOException {

        if (!Files.isDirectory(
                storageRoot, LinkOption.NOFOLLOW_LINKS)
                || !storageRoot.toRealPath().equals(storageRoot)) {

            throw new IOException(
                    "Local storage directory is missing or unsafe");
        }
    }

    private String calculateChecksum(byte[] bytes) {

        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(bytes));

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", ex);
        }
    }
}
