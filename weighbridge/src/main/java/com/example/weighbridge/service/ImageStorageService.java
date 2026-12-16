
package com.example.weighbridge.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ImageStorageService {

    private static final String LOCAL_PREFIX = "local:";

    private final SupabaseStorageService supabaseStorage;
    private final LocalImageStorageService localStorage;
    private final String storageType;

    public ImageStorageService(
            SupabaseStorageService supabaseStorage,
            LocalImageStorageService localStorage,
            @Value("${app.storage.type:supabase}")
            String storageType) {

        this.supabaseStorage = supabaseStorage;
        this.localStorage = localStorage;
        this.storageType = storageType.trim()
                .toLowerCase(Locale.ROOT);

        if (!"local".equals(this.storageType)
                && !"supabase".equals(this.storageType)) {

            throw new IllegalArgumentException(
                    "Unsupported image storage type");
        }
    }

    public String uploadImage(
            Long siteId,
            Integer transactionId,
            String imageType,
            byte[] imageBytes,
            String contentType,
            String checksum) {

        if ("local".equals(storageType)) {

            return LOCAL_PREFIX + localStorage.uploadImage(
                    siteId,
                    transactionId,
                    imageType,
                    imageBytes,
                    contentType,
                    checksum);
        }

        return supabaseStorage.uploadImage(
                siteId,
                transactionId,
                imageType,
                imageBytes,
                contentType,
                checksum);
    }

    public byte[] downloadImage(String storageKey) {

        if (storageKey != null
                && storageKey.startsWith(LOCAL_PREFIX)) {

            return localStorage.downloadImage(
                    storageKey.substring(LOCAL_PREFIX.length()));
        }

        return supabaseStorage.downloadImage(storageKey);
    }

    public String getObjectKey(String storageKey) {

        if (storageKey != null
                && storageKey.startsWith(LOCAL_PREFIX)) {

            return storageKey.substring(LOCAL_PREFIX.length());
        }

        return storageKey;
    }
}
