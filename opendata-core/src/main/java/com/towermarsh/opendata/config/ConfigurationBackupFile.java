/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.foundation.FileOperations;
import com.towermarsh.opendata.foundation.TextEncoding;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Objects;
import java.util.Properties;

/**
 * Versioned encrypted backup container. Only the format identifier and
 * authenticated ciphertext are written to disk. The AES key is not copied.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class ConfigurationBackupFile {

    /**
     * Name of the encrypted backup container within the backup directory.
     */
    static final String FILE_NAME = "configuration-backup.properties";
    /**
     * Supported encrypted backup container format version.
     */
    private static final String FORMAT = "1";
    /**
     * Installation cipher used to encrypt and verify backup payloads.
     */
    private final ConfigurationPasswordCipher cipher;

    /**
     * Creates a container codec using the installation's existing AES cipher.
     *
     * @param cipher configuration cipher
     */
    ConfigurationBackupFile(ConfigurationPasswordCipher cipher) {
        this.cipher = Objects.requireNonNull(cipher, "cipher");
    }

    /**
     * Writes and verifies a backup in a new directory. No plaintext payload is
     * written, even to the staging directory.
     *
     * @param destination new backup directory
     * @param snapshot consistent raw database snapshot
     * @return published absolute directory
     * @throws IOException on filesystem or verification failure
     */
    Path write(Path destination, ConfigurationDatabaseSnapshot snapshot) throws IOException {
        var payload = new Properties();
        payload.putAll(snapshot.payload());
        payload.setProperty("backup.format-version", FORMAT);
        payload.setProperty("backup.application-version", ApplicationIdentity.current().version());
        payload.setProperty("backup.created-at", DateTimeParsers.formatInstant(Instant.now()));
        var serialized = new StringWriter();
        payload.store(serialized, null);
        var encrypted = cipher.encrypt(serialized.toString());
        if (!cipher.isEncrypted(encrypted)) {
            throw new ConfigurationException("Backup encryption did not produce ciphertext.");
        }
        var target = destination.toAbsolutePath().normalize();
        var parent = target.getParent();
        if (parent == null || Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Choose a new backup directory.");
        }
        Files.createDirectories(parent);
        var staging = Files.createTempDirectory(parent, ".opendata-backup-");
        try {
            var outer = new Properties();
            outer.setProperty("backup.format-version", FORMAT);
            outer.setProperty("backup.payload", encrypted);
            try (var writer = Files.newBufferedWriter(staging.resolve(FILE_NAME),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
                outer.store(writer, "OpenData encrypted configuration backup");
            }
            verify(staging, snapshot);
            FileOperations.moveCompleted(staging, target, false);
            return target;
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(staging.resolve(FILE_NAME));
                Files.deleteIfExists(staging);
            } catch (IOException cleanup) {
                exception.addSuppressed(cleanup);
            }
            throw exception;
        }
    }

    /**
     * Authenticates a backup and verifies exact agreement with the expected
     * scope, registry and stored values. Never returns plaintext to callers.
     *
     * @param directory backup directory
     * @param expected snapshot to compare
     * @throws IOException if the file cannot be read or differs
     */
    void verify(Path directory, ConfigurationDatabaseSnapshot expected) throws IOException {
        if (!read(directory).snapshot().equals(expected)) {
            throw new ConfigurationException("Backup does not match the expected configuration snapshot.");
        }
    }

    /**
     * Reads and authenticates a version-one backup. The result remains inside
     * the Core recovery boundary. Release catalogues are not backup files.
     *
     * @param directory backup directory
     * @return authenticated metadata and decoded snapshot
     * @throws IOException on read failure
     */
    DecodedBackup read(Path directory) throws IOException {
        var outer = new Properties();
        try (var input = Files.newInputStream(directory.resolve(FILE_NAME)); var reader = TextEncoding.utf8Reader(input)) {
            outer.load(reader);
            outer.forEach((key, value) -> {
                ConfigurationPropertyReader.validateUnicode((String) key);
                ConfigurationPropertyReader.validateUnicode((String) value);
            });
        }
        var encrypted = outer.getProperty("backup.payload", "");
        if (!FORMAT.equals(outer.getProperty("backup.format-version"))
                || !cipher.isEncrypted(encrypted)) {
            throw new ConfigurationException("Unsupported or unencrypted configuration backup.");
        }
        var payload = new Properties();
        try (var reader = new StringReader(cipher.decrypt(encrypted))) {
            payload.load(reader);
            payload.forEach((key, value) -> {
                ConfigurationPropertyReader.validateUnicode((String) key);
                ConfigurationPropertyReader.validateUnicode((String) value);
            });
        }
        if (!FORMAT.equals(payload.remove("backup.format-version"))
                || !(payload.remove("backup.application-version") instanceof String version) || version.isBlank()
                || !(payload.remove("backup.created-at") instanceof String created)) {
            throw new ConfigurationException("Invalid authenticated backup metadata.");
        }
        Instant timestamp;
        try {
            timestamp = DateTimeParsers.parseIsoInstant(created);
        } catch (RuntimeException exception) {
            throw new ConfigurationException("Invalid authenticated backup timestamp.");
        }
        var values = new java.util.LinkedHashMap<String, String>();
        payload.forEach((key, value) -> values.put((String) key, (String) value));
        return new DecodedBackup(version, timestamp, ConfigurationBackupDecoder.decode(values));
    }

    /**
     * Authenticated backup content for internal recovery only.
     *
     * @param version source application version
     * @param createdAt authenticated creation timestamp
     * @param snapshot decoded configuration
     */
    record DecodedBackup(
            String version,
            Instant createdAt,
            ConfigurationDatabaseSnapshot snapshot) {

        /**
         * @return redacted diagnostic representation
         */
        @Override
        public String toString() {
            return "DecodedBackup[protected]";
        }
    }
}
