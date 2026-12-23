/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginDirectoryProperty;
import com.towermarsh.opendata.validation.PluginPropertyValues;
import java.nio.file.Path;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Typed configuration for the Octopus Energy adjustment plugin.
 *
 * @param accountNumber Octopus account number used as the filename prefix
 * @param inputDirectory source PDF directory
 * @param workingDirectory temporary working directory
 * @param archiveDirectory post-commit archive directory
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public record OctopusAdjustmentConfiguration(
        String accountNumber,
        Path inputDirectory,
        Path workingDirectory,
        Path archiveDirectory) {

    /**
     * Property key for the Octopus account-number filename prefix.
     */
    public static final String PROP_ACCOUNT_NUMBER = "account.number";

    /** Pattern restricting account identifiers used in adjustment filename matching to letters, digits and hyphens. */
    private static final Pattern SAFE_ACCOUNT_NUMBER = Pattern.compile("[A-Za-z0-9][A-Za-z0-9-]*");

    /**
     * Validates and normalises record components.
     */
    public OctopusAdjustmentConfiguration {
        accountNumber = requireSafeAccountNumber(accountNumber);
        Objects.requireNonNull(inputDirectory, "inputDirectory");
        Objects.requireNonNull(workingDirectory, "workingDirectory");
        Objects.requireNonNull(archiveDirectory, "archiveDirectory");
    }

    /**
     * Builds typed adjustment configuration from a resolved plugin definition.
     *
     * @param definition resolved plugin definition
     * @return typed adjustment configuration
     * @since 3.1.0
     */
    public static OctopusAdjustmentConfiguration from(PluginDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (!OctopusAdjustmentPlugin.PLUGIN_ID.equalsIgnoreCase(definition.id())) {
            throw new IllegalArgumentException(
                    "Expected plugin id '" + OctopusAdjustmentPlugin.PLUGIN_ID
                    + "' but received '" + definition.id() + "'");
        }

        var properties = new PluginPropertyValues(definition);
        return new OctopusAdjustmentConfiguration(
                properties.requiredText(PROP_ACCOUNT_NUMBER),
                properties.requiredPath(PluginDirectoryProperty.INPUT.key()),
                properties.requiredPath(PluginDirectoryProperty.WORKING.key()),
                properties.requiredPath(PluginDirectoryProperty.ARCHIVE.key()));
    }

    /**
     * Validates safe account number.
     *
     * @param value value of value
     * @return result of require safe account number
     */
    private static String requireSafeAccountNumber(String value) {
        Objects.requireNonNull(value, "accountNumber");
        var result = value.trim();
        if (result.isEmpty()) {
            throw new IllegalArgumentException("accountNumber must not be blank");
        }
        if (result.indexOf('/') >= 0 || result.indexOf('\\') >= 0
                || !SAFE_ACCOUNT_NUMBER.matcher(result).matches()) {
            throw new IllegalArgumentException(
                    "accountNumber must contain only letters, digits and hyphens and must be safe as a filename prefix");
        }
        return result;
    }
}
