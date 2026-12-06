/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import java.lang.reflect.InvocationTargetException;

/**
 * Creates configured plugin classes named in plugin properties.
 *
 * @author Terry Curran
 * @since 3.3.0
 * @version 4.4.0
 */
public class ReflectionPluginFactory implements PluginFactory {

    /**
     * Creates one executable plugin instance from the resolved definition.
     *
     * @param plugin resolved plugin descriptor and definition
     * @return executable plugin instance
     */
    @Override
    public OpenDataPlugin create(final ResolvedPlugin plugin) {
        var className = plugin.descriptor().implementationClass();
 //       // debugging code
        System.out.println("Classpath:");
System.out.println(System.getProperty("java.class.path"));

System.out.println("Module path:");
System.out.println(System.getProperty("jdk.module.path"));

System.out.println("Resolved modules:");
ModuleLayer.boot().modules().stream()
        .map(Module::getName)
        .sorted()
        .forEach(System.out::println);
//        // debugging code
        try {
            var implementation = Class.forName(
                    className, true, Thread.currentThread().getContextClassLoader());
            return instantiate(implementation.asSubclass(OpenDataPlugin.class), plugin.definition());
        } catch (ClassCastException exception) {
            throw new PluginRegistryException(
                    "Plugin class does not implement OpenDataPlugin: " + className, exception);
        } catch (ClassNotFoundException exception) {
            throw new PluginRegistryException("Plugin implementation class was not found: " + className, exception);
        } catch (ReflectiveOperationException exception) {
            var cause = exception instanceof InvocationTargetException invocation
                    && invocation.getCause() != null ? invocation.getCause() : exception;
            throw new PluginRegistryException("Unable to create plugin implementation: " + className, cause);
        }
    }

    /**
     * Creates the plugin using its configuration-aware constructor when available,
     * otherwise falling back to the public no-argument constructor.
     *
     * @param implementation plugin implementation class
     * @param definition resolved plugin configuration
     * @return newly created plugin instance
     * @throws ReflectiveOperationException if instantiate fails
     */
    private static OpenDataPlugin instantiate(
            final Class<? extends OpenDataPlugin> implementation,
            final PluginDefinition definition) throws ReflectiveOperationException {
        try {
            return implementation.getConstructor(PluginDefinition.class).newInstance(definition);
        } catch (NoSuchMethodException missingConfiguredConstructor) {
            return implementation.getConstructor().newInstance();
        }
    }
}
