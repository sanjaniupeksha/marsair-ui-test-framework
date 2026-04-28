package com.st.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Handles AES encryption/decryption of credentials stored in passwords_*.properties.
 * Encrypted values use format: ENC(ciphertext)
 * Decryption key: env var SECRETS_KEY or JVM -Dsecrets.key
 * To encrypt: run main() with args: <plaintext> <secretKey>
 */
public class SecretManager {
    private static final Logger logger = LoggerFactory.getLogger(SecretManager.class);
    private static final String ENCRYPTED_PREFIX = "ENC(";
    private static final String ENCRYPTED_SUFFIX = ")";
    private static final String ALGORITHM = "AES";
    private static final int KEY_SIZE = 128;

    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(ENCRYPTED_PREFIX) && value.endsWith(ENCRYPTED_SUFFIX);
    }

    /** Returns plaintext if not encrypted, decrypts if ENC(...) format. */
    public static String decrypt(String encryptedValue) {
        if (encryptedValue == null || encryptedValue.isBlank()) return encryptedValue;
        if (!isEncrypted(encryptedValue)) return encryptedValue;

        String ciphertext = encryptedValue.substring(ENCRYPTED_PREFIX.length(), encryptedValue.length() - ENCRYPTED_SUFFIX.length());

        String secretKey = System.getenv("SECRETS_KEY");
        if (secretKey == null || secretKey.isBlank()) secretKey = System.getProperty("secrets.key");

        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException(
                "Encrypted credentials found but SECRETS_KEY env var or -Dsecrets.key is not set.");
        }

        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, generateKey(secretKey));
            return new String(cipher.doFinal(Base64.getDecoder().decode(ciphertext)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed. Check SECRETS_KEY and that value is validly encrypted.", e);
        }
    }

    /** Encrypts plainValue and returns ENC(ciphertext). */
    public static String encrypt(String plainValue, String secretKey) {
        if (plainValue == null || plainValue.isBlank()) return plainValue;
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, generateKey(secretKey));
            return ENCRYPTED_PREFIX + Base64.getEncoder().encodeToString(
                    cipher.doFinal(plainValue.getBytes(StandardCharsets.UTF_8))) + ENCRYPTED_SUFFIX;
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    private static SecretKey generateKey(String password) throws Exception {
        KeyGenerator keyGen = KeyGenerator.getInstance(ALGORITHM);
        keyGen.init(KEY_SIZE, new java.security.SecureRandom(password.getBytes()));
        return keyGen.generateKey();
    }

    /**
     * CLI tool to generate encrypted values for properties files.
     * Usage: SecretManager <plaintext> <secretKey>
     * Then store result in passwords_*.properties and run tests with -Dsecrets.key=<secretKey>
     */
    public static void main(String[] args) {
        if (args.length < 2) {
            logger.error("Usage: SecretManager <plaintext> <secretKey>");
            System.exit(1);
        }
        String encrypted = encrypt(args[0], args[1]);
        logger.info("Encrypted value: {}", encrypted);
        logger.info("Store in passwords_*.properties as: <key>={}", encrypted);
        logger.info("Run tests with: mvn test -Dsecrets.key={}", args[1]);
    }
}
