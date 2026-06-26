package com.ai.gateway.starter.web.encrypt;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.RSAKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class CryptoUtils {

    private static final int AES_KEY_SIZE = 128;
    private static final int GCM_NONCE_LENGTH = 12;
    private static final int GCM_TAG_BIT_LENGTH = 128;
    private static final int MIN_RSA_KEY_SIZE = 2048;
    private static final OAEPParameterSpec OAEP_SHA256_MGF1_SHA256 = new OAEPParameterSpec(
            "SHA-256",
            "MGF1",
            MGF1ParameterSpec.SHA256,
            PSource.PSpecified.DEFAULT
    );

    private CryptoUtils() {
    }

    public static SecretKey generateAesKey() throws GeneralSecurityException {
        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
        keyGenerator.init(AES_KEY_SIZE);
        return keyGenerator.generateKey();
    }

    public static String aesGcmEncrypt(String plaintext, SecretKey key) throws GeneralSecurityException {
        byte[] nonce = new byte[GCM_NONCE_LENGTH];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_BIT_LENGTH, nonce);
        cipher.init(Cipher.ENCRYPT_MODE, key, gcmSpec);
        byte[] ciphertextAndTag = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        byte[] output = new byte[nonce.length + ciphertextAndTag.length];
        System.arraycopy(nonce, 0, output, 0, nonce.length);
        System.arraycopy(ciphertextAndTag, 0, output, nonce.length, ciphertextAndTag.length);
        return Base64.getEncoder().encodeToString(output);
    }

    public static PublicKey parseRsaPublicKey(String publicKeyBase64) {
        byte[] publicKeyBytes;
        try {
            publicKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("invalid RSA public key format", ex);
        }
        PublicKey publicKey;
        try {
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(publicKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            publicKey = keyFactory.generatePublic(keySpec);
        } catch (GeneralSecurityException ex) {
            throw new IllegalArgumentException("invalid RSA public key format", ex);
        }
        if (!"RSA".equalsIgnoreCase(publicKey.getAlgorithm())) {
            throw new IllegalArgumentException("public key algorithm must be RSA");
        }
        if (!(publicKey instanceof RSAKey rsaKey) || rsaKey.getModulus().bitLength() < MIN_RSA_KEY_SIZE) {
            throw new IllegalArgumentException("RSA key size must be greater than or equal to 2048");
        }
        return publicKey;
    }

    public static String rsaEncryptByPublicKey(byte[] data, String publicKeyBase64) throws GeneralSecurityException {
        PublicKey publicKey = parseRsaPublicKey(publicKeyBase64);
        return rsaEncryptByPublicKey(data, publicKey);
    }

    public static String rsaEncryptByPublicKey(byte[] data, PublicKey publicKey) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey, OAEP_SHA256_MGF1_SHA256);
        byte[] encrypted = cipher.doFinal(data);
        return Base64.getEncoder().encodeToString(encrypted);
    }
}
