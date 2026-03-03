package com.ioms.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * SecretManager handles encryption and decryption of sensitive credentials using AES encryption.
 *
 * <b>How it works:</b>
 * <ul>
 *   <li>Encrypted values are stored in passwords_*.properties files with prefix "ENC(" and suffix ")".</li>
 *   <li>Example: admin.password=ENC(U2FsdGVkX1NyNx...))</li>
 *   <li>At runtime, the decryption key is read from environment variable SECRETS_KEY or system property secrets.key.</li>
 *   <li>Call decrypt(encryptedValue) to get the plaintext value.</li>
 * </ul>
 *
 * <b>To generate encrypted values:</b>
 * <pre>
 *   java -cp target/classes:target/test-classes com.ioms.utils.SecretManager "my-password" "my-secret-key"
 *   // Output: Encrypted value is: U2FsdGVkX1NyNx...
 * </pre>
 *
 * <b>Usage in test:</b>
 * <pre>
 *   String plainPassword = SecretManager.decrypt("U2FsdGVkX1NyNx...");
 * </pre>
 */
public class SecretManager {
    private static final Logger logger = LoggerFactory.getLogger(SecretManager.class);
    private static final String ENCRYPTED_PREFIX = "ENC(";
    private static final String ENCRYPTED_SUFFIX = ")";
    private static final String ALGORITHM = "AES";
    private static final int KEY_SIZE = 128; // 128-bit AES key

    /**
     * Check if a value is encrypted (starts with ENC( and ends with )).
     */
    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(ENCRYPTED_PREFIX) && value.endsWith(ENCRYPTED_SUFFIX);
    }

    /**
     * Decrypt an encrypted value.
     * If the value is not encrypted, return it as-is (plaintext fallback).
     * @param encryptedValue the encrypted value (format: "ENC(ciphertext)")
     * @return decrypted plaintext
     * @throws IllegalStateException if decryption key is not available
     */
    public static String decrypt(String encryptedValue) {
        if (encryptedValue == null || encryptedValue.isBlank()) {
            return encryptedValue;
        }

        // If not encrypted, return as-is (plaintext mode for dev/testing)
        if (!isEncrypted(encryptedValue)) {
            logger.debug("Value is not encrypted, returning plaintext");
            return encryptedValue;
        }

        // Extract ciphertext from ENC(...) wrapper
        String ciphertext = encryptedValue.substring(ENCRYPTED_PREFIX.length(), encryptedValue.length() - ENCRYPTED_SUFFIX.length());

        // Get decryption key from environment or system property
        String secretKey = System.getenv("SECRETS_KEY");
        if (secretKey == null || secretKey.isBlank()) {
            secretKey = System.getProperty("secrets.key");
        }

        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "Encrypted credentials found but SECRETS_KEY environment variable or -Dsecrets.key system property is not set. " +
                            "Provide the decryption key to decrypt credentials."
            );
        }

        try {
            SecretKey key = generateKey(secretKey);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key);

            byte[] decodedBytes = Base64.getDecoder().decode(ciphertext);
            byte[] decryptedBytes = cipher.doFinal(decodedBytes);
            String decrypted = new String(decryptedBytes, StandardCharsets.UTF_8);
            logger.debug("Successfully decrypted value");
            return decrypted;
        } catch (Exception e) {
            logger.error("Failed to decrypt value: {}", e.getMessage());
            throw new RuntimeException("Decryption failed. Check if SECRETS_KEY is correct and value is validly encrypted.", e);
        }
    }

    /**
     * Encrypt a plaintext value.
     * @param plainValue the plaintext value to encrypt
     * @param secretKey the encryption key
     * @return encrypted value in format "ENC(ciphertext)"
     */
    public static String encrypt(String plainValue, String secretKey) {
        if (plainValue == null || plainValue.isBlank()) {
            return plainValue;
        }

        try {
            SecretKey key = generateKey(secretKey);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] encryptedBytes = cipher.doFinal(plainValue.getBytes(StandardCharsets.UTF_8));
            String encodedCiphertext = Base64.getEncoder().encodeToString(encryptedBytes);
            return ENCRYPTED_PREFIX + encodedCiphertext + ENCRYPTED_SUFFIX;
        } catch (Exception e) {
            logger.error("Failed to encrypt value: {}", e.getMessage());
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Generate an AES secret key from a string password.
     */
    private static SecretKey generateKey(String password) throws Exception {
        KeyGenerator keyGen = KeyGenerator.getInstance(ALGORITHM);
        keyGen.init(KEY_SIZE, new java.security.SecureRandom(password.getBytes()));
        return keyGen.generateKey();
    }

    /**
     * Main method to generate encrypted values for passwords_*.properties files.
     * Usage:
     *   java -cp target/classes:target/test-classes com.ioms.utils.SecretManager "myPassword" "mySecretKey"
     *
     * @param args [0] = plaintext value to encrypt, [1] = secret key
     */
    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: SecretManager <plaintext> <secretKey>");
            System.out.println("Example: SecretManager 'myPassword123' 'MySecretKey2026'");
            System.out.println("Output: ENC(U2FsdGVkX1NyNx...)");
            System.out.println("\nThen store in passwords_*.properties as:");
            System.out.println("admin.password=ENC(U2FsdGVkX1NyNx...)");
            System.out.println("\nThen run tests with: mvn test -Dsecrets.key=MySecretKey2026");
            System.exit(1);
        }

        String plainValue = args[0];
        String secretKey = args[1];

        String encrypted = encrypt(plainValue, secretKey);
        System.out.println("\n=== Encryption Result ===");
        System.out.println("Plaintext: " + plainValue);
        System.out.println("Secret Key: " + secretKey);
        System.out.println("Encrypted value is:\n" + encrypted);
        System.out.println("\n=== Next Steps ===");
        System.out.println("1. Copy the encrypted value above (without 'ENC()' wrapper if you just want to check)");
        System.out.println("2. Add this line to src/test/resources/config/passwords_sit.properties (or passwords_uat.properties):");
        System.out.println("   admin.password=" + encrypted);
        System.out.println("3. Run tests with the decryption key:");
        System.out.println("   mvn test -Dsecrets.key=" + secretKey + " -Dtest=UICucumberTestRunner -Denvironment=sit");
    }
}
