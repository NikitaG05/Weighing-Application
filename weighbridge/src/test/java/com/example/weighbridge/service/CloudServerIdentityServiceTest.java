package com.example.weighbridge.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class CloudServerIdentityServiceTest {

    @TempDir
    Path tempDir;

    private static final String URL =
            "https://identity-test.example.com";

    private static final String NONCE =
            "a".repeat(64);

    @Test
    void validSignatureAndExpiry() throws Exception {

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(3072);

        KeyPair keys = generator.generateKeyPair();

        Path keyFile = tempDir.resolve("private.pem");

        Files.writeString(keyFile,
                "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getEncoder().encodeToString(
                        keys.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n");

        CloudServerIdentityService service =
                new CloudServerIdentityService(
                        keyFile.toString(), URL);

        long before = Instant.now().getEpochSecond();

        var proof = service.signChallenge(NONCE);

        assertEquals(URL, proof.publicUrl());
        assertEquals(NONCE, proof.nonce());
        assertTrue(proof.issuedAt() >= before);
        assertTrue(proof.issuedAt()
                <= Instant.now().getEpochSecond());

        assertEquals(60L,
                proof.expiresAt() - proof.issuedAt());

        String payload = String.join("\n",
                "TAREX-SERVER-IDENTITY-V1",
                proof.publicUrl(),
                proof.nonce(),
                Long.toString(proof.issuedAt()),
                Long.toString(proof.expiresAt()));

        byte[] signature = Base64.getDecoder()
                .decode(proof.signature());

        Signature verifier =
                Signature.getInstance("SHA256withRSA");

        verifier.initVerify(keys.getPublic());

        verifier.update(
                payload.getBytes(StandardCharsets.UTF_8));

        assertTrue(verifier.verify(signature));

        // Reject modified payload
        verifier.initVerify(keys.getPublic());

        verifier.update(
                payload.replace(URL,
                        "https://wrong.example.com")
                        .getBytes(StandardCharsets.UTF_8));

        assertFalse(verifier.verify(signature));

        // Reject incorrect public key
        KeyPair wrongKeys = generator.generateKeyPair();

        verifier.initVerify(wrongKeys.getPublic());

        verifier.update(
                payload.getBytes(StandardCharsets.UTF_8));

        assertFalse(verifier.verify(signature));
    }

    @Test
    void rejectsInvalidNonce() {

        var service = new CloudServerIdentityService(
                "unused.pem", URL);

        assertThrows(IllegalArgumentException.class,
                () -> service.signChallenge("invalid"));

        assertThrows(IllegalArgumentException.class,
                () -> service.signChallenge(null));
    }

    @Test
    void rejectsInvalidPublicUrls() {

        String[] invalidUrls = {
                "http://example.com",
                "https://example.com/path",
                "https://example.com/",
                "https://example.com:443",
                "https://example.com?test=1",
                "https://example.com#fragment",
                "https://user@example.com"
        };

        for (String url : invalidUrls) {

            assertThrows(IllegalArgumentException.class,
                    () -> new CloudServerIdentityService(
                            "unused.pem", url));
        }
    }

    @Test
    void rejectsMissingConfiguration() {

        var service =
                new CloudServerIdentityService("", "");

        assertThrows(IllegalStateException.class,
                () -> service.signChallenge(NONCE));
    }
}