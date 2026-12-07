package com.example.weighbridge.service;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import org.springframework.stereotype.Component;
@Component
public class DeviceSignatureVerifier {
    public boolean verify(String publicKeyBase64, byte[] challenge, String signatureBase64) {
        try {
            if (publicKeyBase64 == null) return false;
            if (publicKeyBase64.length() > 4096) return false;
            if (signatureBase64 == null) return false;
            if (signatureBase64.length() > 1024) return false;
            if (challenge == null) return false;
            if (challenge.length == 0) return false;
            if (challenge.length > 4096) return false;
            byte[] encodedKey = Base64.getDecoder().decode(publicKeyBase64);
            var key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encodedKey));
            if (!(key instanceof RSAPublicKey rsaKey)) return false;
            if (rsaKey.getModulus().bitLength() != 2048) return false;
            byte[] signature = Base64.getDecoder().decode(signatureBase64);
            if (signature.length != 256) return false;
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(rsaKey);
            verifier.update(challenge);
            return verifier.verify(signature);
        } catch (java.security.GeneralSecurityException e) {
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}