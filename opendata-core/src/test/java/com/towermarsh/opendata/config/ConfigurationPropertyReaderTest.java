/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies consistent decoding and case-insensitive property keys.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ConfigurationPropertyReaderTest {

    /**
     * Checks standard Java properties decoding and deterministic ordering.
     */
    @Test
    void readsNormalisedValues() throws Exception {
        var values = ConfigurationPropertyReader.read(new StringReader(
                "Zeta=  café  \nAlpha=first\nBETA=\n"));
        assertEquals(List.of("alpha", "beta", "zeta"), values.keySet().stream().sorted().toList());
        assertEquals("café", values.get("zeta"));
        assertEquals("", values.get("beta"));
        assertEquals("first", values.get("alpha"));
    }

    /**
     * Checks aliases with identical values are harmless, conflicting ones fail.
     */
    @Test
    void rejectsConflictingKeysWithoutExposingValues() throws Exception {
        var matching = ConfigurationPropertyReader.read(new StringReader("Setting=one\nsetting=one\n"));
        assertEquals(1, matching.size());
        var error = assertThrows(ConfigurationException.class, ()
                -> ConfigurationPropertyReader.read(new StringReader("Setting=secret-one\nsetting=secret-two\n")));
        assertEquals("Conflicting configuration property: setting", error.getMessage());
        assertFalse(error.getMessage().contains("secret"));
    }

    /**
     * Rejects empty property names.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsBlankKeys() {
        assertThrows(ConfigurationException.class,
                () -> ConfigurationPropertyReader.read(new StringReader("=value\n")));
    }
}
