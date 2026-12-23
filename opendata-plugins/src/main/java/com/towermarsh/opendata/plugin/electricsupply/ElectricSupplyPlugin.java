/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import java.util.Objects;

/**
 * NESO historic generation mix ingestion plugin.
 *
 * <p>
 * Follows the standard five-step pipeline:
 * {@link ElectricSupplyInitialise initialise} (configuration and
 * orchestration), extract (download CSV resources), transform (parse rows),
 * load (upsert into {@code electricsupply.GenerationMix}) and finalise (clean
 * up and report). Database objects are created by {@link RegisterPlugin}.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ElectricSupplyPlugin implements OpenDataPlugin {

    /**
     * Stable plugin identifier.
     */
    public static final String PLUGIN_ID = "electric-supply";

    /** Configured pipeline entry point used to execute the plugin. */
    private final ElectricSupplyInitialise initialise;

    /**
     * Creates the plugin from its resolved definition.
     *
     * @param definition resolved plugin definition
     */
    public ElectricSupplyPlugin(PluginDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (!PLUGIN_ID.equals(definition.id())) {
            throw new IllegalArgumentException("Wrong plugin id: " + definition.id());
        }
        this.initialise = new ElectricSupplyInitialise(NesoSettings.from(definition, "historic-generation-mix"));
    }

    /**
     * {@inheritDoc}
     *
     * @param context input context
     * @return result of execute
     * @throws Exception if execute fails
     */
    @Override
    public PluginMetrics execute(PluginExecutionContext context) throws Exception {
        return initialise.execute(Objects.requireNonNull(context, "context"));
    }

    /**
     * Validates a proposed configuration without creating pipeline resources,
     * opening connections or executing ETL.
     *
     * @param definition proposed resolved plugin definition
     * @since 4.5.0
     */
    public static void validateConfiguration(PluginDefinition definition) {
        NesoSettings.from(definition, "historic-generation-mix");
    }
}
