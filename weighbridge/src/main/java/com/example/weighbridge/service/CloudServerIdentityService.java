package com.example.weighbridge.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@Service
public class CloudServerIdentityService {

    private final String keyPath;
    private final String publicUrl;

    public CloudServerIdentityService(
            @Value("${app.server-identity.private-key-path:}")
            String keyPath,
            @Value("${app.server-identity.public-url:}")
            String publicUrl) {

        this.keyPath = keyPath;

        this.publicUrl = publicUrl.isBlank()
                ? ""
                : validatePublicUrl(publicUrl);
    }

    // Validate the configured public HTTPS URL
    private static String validatePublicUrl(String value) {

        URI uri = URI.create(value);

        if (!"https".equals(uri.getScheme())
                || uri.getHost() == null
                || uri.getRawUserInfo() != null
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || uri.getPort() != -1
                || !uri.getRawPath().isEmpty()
                || !value.equals("https://" + uri.getHost())
                || !uri.getHost().equals(
                        uri.getHost().toLowerCase(Locale.ROOT))) {

            throw new IllegalArgumentException(
                    "Invalid server identity public URL");
        }

        return value;
    }

    // Generate a signed server identity challenge
    public IdentityProof signChallenge(String nonce)
            throws Exception {

        if (keyPath.isBlank() || publicUrl.isBlank()) {
            throw new IllegalStateException(
                    "Server identity is not configured");
        }

        if (nonce == null
                || !nonce.matches("[a-f0-9]{64}")) {

            throw new IllegalArgumentException(
                    "Invalid identity challenge");
        }

        String pem = Files.readString(Path.of(keyPath))
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

        PrivateKey privateKey = KeyFactory
                .getInstance("RSA")
                .generatePrivate(
                        new PKCS8EncodedKeySpec(
                                Base64.getDecoder().decode(pem)));

        long issuedAt = Instant.now().getEpochSecond();
        long expiresAt = issuedAt + 60;

        String payload = String.join("\n",
                "TAREX-SERVER-IDENTITY-V1",
                publicUrl,
                nonce,
                Long.toString(issuedAt),
                Long.toString(expiresAt));

        Signature signer =
                Signature.getInstance("SHA256withRSA");

        signer.initSign(privateKey);

        signer.update(
                payload.getBytes(StandardCharsets.UTF_8));

        String signature = Base64.getEncoder()
                .encodeToString(signer.sign());

        return new IdentityProof(
                publicUrl,
                nonce,
                issuedAt,
                expiresAt,
                signature);
    }

    // Signed identity response
    public record IdentityProof(
            String publicUrl,
            String nonce,
            long issuedAt,
            long expiresAt,
            String signature) {
    }
}