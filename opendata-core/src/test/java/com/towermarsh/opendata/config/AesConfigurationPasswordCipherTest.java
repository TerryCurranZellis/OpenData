/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for short, authenticated AES-256-GCM password values.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class AesConfigurationPasswordCipherTest {

    /** Isolated temporary directory for AES key and encryption fixtures. */
    @TempDir
    Path temporaryDirectory;

    /**
     * New cipher.
     *
     * @param fileName file name
     * @return result of new cipher
     * @throws Exception if new cipher fails
     */
    private AesConfigurationPasswordCipher newCipher(String fileName) throws Exception {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        Path file = temporaryDirectory.resolve(fileName);
        Files.writeString(file, Base64.getEncoder().encodeToString(key), StandardCharsets.US_ASCII);
        return new AesConfigurationPasswordCipher(file);
    }

    /**
     * Verifies that the implementation round trips with short ciphertext.
     *
     * @throws Exception if round trips with short ciphertext fails
     */
    @Test
    void roundTripsWithShortCiphertext() throws Exception {
        var cipher = newCipher("key-a.txt");
        String encrypted = cipher.encrypt("SQL-Password12");
        assertTrue(encrypted.startsWith("{aes}"));
        assertTrue(encrypted.length() < 80);
        assertEquals("SQL-Password12", cipher.decrypt(encrypted));
        assertEquals(encrypted, cipher.encrypt(encrypted));
    }

    /**
     * Verifies that the implementation uses fresh nonce for every encryption.
     *
     * @throws Exception if uses fresh nonce for every encryption fails
     */
    @Test
    void usesFreshNonceForEveryEncryption() throws Exception {
        var cipher = newCipher("key-a.txt");
        assertNotEquals(cipher.encrypt("same password"), cipher.encrypt("same password"));
    }

    /**
     * Verifies that the implementation rejects wrong key and modified
     * ciphertext.
     *
     * @throws Exception if rejects wrong key and modified ciphertext fails
     */
    @Test
    void rejectsWrongKeyAndModifiedCiphertext() throws Exception {
        var first = newCipher("key-a.txt");
        var second = newCipher("key-b.txt");
        String encrypted = first.encrypt("secret");
        assertThrows(ConfigurationException.class,
                () -> second.decrypt(encrypted));
        // Change a nonce byte (rather than unused low bits of the Base64 char).
        int position = AesConfigurationPasswordCipher.ENCRYPTED_PREFIX.length() + 2;
        char oldCharacter = encrypted.charAt(position);
        String modified = encrypted.substring(0, position)
                + (oldCharacter == 'A' ? 'B' : 'A')
                + encrypted.substring(position + 1);
        assertThrows(ConfigurationException.class,
                () -> first.decrypt(modified));
    }

    /**
     * Verifies that the implementation supports plaintext during migration but
     * refuses legacy rsa.
     *
     * @throws Exception if supports plaintext during migration but refuses
     * legacy rsa fails
     */
    @Test
    void supportsPlaintextDuringMigrationButRefusesLegacyRsa() throws Exception {
        var cipher = newCipher("key-a.txt");
        assertEquals("plain", cipher.decrypt("plain"));
        assertFalse(cipher.isEncrypted("plain"));
        assertThrows(ConfigurationException.class,
                () -> cipher.decrypt("{enc}legacy"));
        assertThrows(ConfigurationException.class,
                () -> cipher.encrypt("{enc}legacy"));
    }

    /**
     * Verifies that the implementation fails when key file is missing.
     */
    @Test
    void failsWhenKeyFileIsMissing() {
        var cipher = new AesConfigurationPasswordCipher(
                temporaryDirectory.resolve("missing.key"));
        assertThrows(ConfigurationException.class,
                () -> cipher.encrypt("secret"));
    }

    /**
     * Encryption preserves Unicode without normalisation or stripping FEFF
     * and rejects invalid surrogate input instead of replacing characters.
     *
     * @throws Exception if fixture setup fails
     */
    @Test
    void preservesExactUnicodeSecrets() throws Exception {
        var cipher = newCipher("unicode.key");
        var text = "\uFEFF Llŷn cafe\u0301 中文 \uD83D\uDE80 £€ ";
        assertEquals(text, cipher.decrypt(cipher.encrypt(text)));
        assertThrows(ConfigurationException.class, () -> cipher.encrypt("bad\uD800"));
        assertThrows(ConfigurationException.class, () -> cipher.encrypt("bad\uDC00"));
    }
}
