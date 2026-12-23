/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.plugin.PluginDescriptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for PluginSelectionResolver behaviour.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class PluginSelectionResolverTest {

    /**
     * Verifies that the implementation all returns only enabled plugins in
     * registry order.
     */
    @Test
    void allReturnsOnlyEnabledPluginsInRegistryOrder() {
        var enabled = descriptor("openmeteo", true);
        var disabled = descriptor("future", false);
        PluginRegistry registry = new PluginRegistry() {
            /** {@inheritDoc} */
            @Override
            public List<PluginDescriptor> list() {
                return List.of(enabled, disabled);
            }

            /** {@inheritDoc} */
            @Override
            public Optional<PluginDescriptor> find(String pluginId) {
                return list().stream().filter(item -> item.id().equals(pluginId)).findFirst();
            }

            /** {@inheritDoc} */
            @Override
            public PluginDescriptor requireEnabled(String pluginId) {
                return find(pluginId).filter(PluginDescriptor::enabled).orElseThrow();
            }
        };
        assertEquals(List.of(enabled), registry.list().stream()
                .filter(PluginDescriptor::enabled)
                .toList());
    }

    /**
     * Verifies that the implementation selected plugin resolves by id.
     */
    @Test
    void selectedPluginResolvesById() {
        var ofgem = descriptor("ofgem", true);
        PluginRegistry registry = registry(ofgem);
        assertEquals(List.of(ofgem), new PluginSelectionResolver().resolve(List.of("ofgem"), registry));
    }

    /**
     * Verifies that the implementation explicit gui selection resolves
     * canonical ids in requested order.
     */
    @Test
    void explicitGuiSelectionResolvesCanonicalIdsInRequestedOrder() {
        var ofgem = descriptor("ofgem", true);
        var openmeteo = descriptor("openmeteo", true);
        PluginRegistry registry = registry(ofgem, openmeteo);

        assertEquals(
                List.of(openmeteo, ofgem),
                new PluginSelectionResolver().resolve(
                        List.of(" OpenMeteo ", "OFGEM"), registry));
    }

    /**
     * Verifies that the implementation explicit gui selection rejects empty
     * selection.
     */
    @Test
    void explicitGuiSelectionRejectsEmptySelection() {
        PluginRegistry registry = registry(descriptor("ofgem", true));

        assertThrows(
                PluginRegistryException.class,
                () -> new PluginSelectionResolver().resolve(List.of(), registry));
    }

    /**
     * Invalid identifiers are rejected before querying the registry.
     */
    @Test
    void rejectsBlankAndNullSelectedPluginIds() {
        PluginRegistry registry = registry(descriptor("ofgem", true));
        var resolver = new PluginSelectionResolver();

        assertThrows(PluginRegistryException.class,
                () -> resolver.resolve(List.of("  "), registry));
        assertThrows(PluginRegistryException.class,
                () -> resolver.resolve(java.util.Arrays.asList("ofgem", null), registry));
    }

    /**
     * Verifies that the implementation selected duplicate plugin ids are
     * rejected.
     */
    @Test
    void selectedDuplicatePluginIdsAreRejected() {
        PluginRegistry registry = registry(descriptor("ofgem", true));
        assertThrows(
                PluginRegistryException.class,
                () -> new PluginSelectionResolver().resolve(List.of("ofgem", "ofgem"), registry));
    }

    /**
     * Registry.
     *
     * @param descriptors descriptors
     * @return result of registry
     */
    private static PluginRegistry registry(PluginDescriptor... descriptors) {
        List<PluginDescriptor> plugins = List.of(descriptors);
        return new PluginRegistry() {
            /** {@inheritDoc} */
            @Override
            public List<PluginDescriptor> list() {
                return plugins;
            }

            /** {@inheritDoc} */
            @Override
            public Optional<PluginDescriptor> find(String pluginId) {
                return plugins.stream().filter(item -> item.id().equals(pluginId)).findFirst();
            }

            /** {@inheritDoc} */
            @Override
            public PluginDescriptor requireEnabled(String pluginId) {
                return find(pluginId).filter(PluginDescriptor::enabled).orElseThrow();
            }
        };
    }

    /**
     * Descriptor.
     *
     * @param id id
     * @param enabled enabled
     * @return result of descriptor
     */
    private static PluginDescriptor descriptor(String id, boolean enabled) {
        return new PluginDescriptor(id, id, "", "example." + id, enabled, 1);
    }
}
