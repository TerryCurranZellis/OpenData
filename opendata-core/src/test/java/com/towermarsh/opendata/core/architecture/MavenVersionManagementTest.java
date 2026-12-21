/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

/**
 * Protects the parent-owned Maven version catalogue established by ADR-0074.
 * Reads source POMs, not effective POMs, so local overrides cannot be hidden by
 * inheritance or interpolation.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
class MavenVersionManagementTest {

    /**
     * Requires the parent management entries to use defined, fixed version
     * properties and unique artifact coordinates.
     *
     * @throws Exception if a POM cannot be parsed
     */
    @Test
    void parentManagementUsesCentralVersionProperties() throws Exception {
        var parent = readPom(repositoryRoot().resolve("pom.xml"));
        var properties = requiredChild(parent, "properties");
        var dependencies = dependencyManagement(parent);
        var plugins = pluginManagement(parent);
        var dependencyKeys = new HashSet<String>();
        for (var dependency : dependencies) {
            assertTrue(dependencyKeys.add(dependencyKey(dependency)),
                    "Duplicate managed dependency: " + dependencyKey(dependency));
            checkVersionProperty(dependency, properties, true);
        }
        var pluginKeys = new HashSet<String>();
        for (var plugin : plugins) {
            assertTrue(pluginKeys.add(pluginKey(plugin)), "Duplicate managed plugin: " + pluginKey(plugin));
            checkVersionProperty(plugin, properties, false);
            for (var dependency : childrenOf(plugin, "dependencies", "dependency")) {
                checkVersionProperty(dependency, properties, false);
            }
        }
        for (var plugin : buildAndReportingPlugins(parent)) {
            assertTrue(pluginKeys.contains(pluginKey(plugin)), "Unmanaged parent plugin: " + pluginKey(plugin));
            if (!value(plugin, "version").isEmpty()) {
                checkVersionProperty(plugin, properties, false);
                var managed = plugins.stream()
                        .filter(candidate -> pluginKey(candidate).equals(pluginKey(plugin)))
                        .findFirst().orElseThrow();
                assertEquals(value(managed, "version"), value(plugin, "version"),
                        "Parent plugin version override: " + pluginKey(plugin));
            }
        }
    }

    /**
     * Prevents local version elements, management sections and version
     * properties in child POMs, including declarations inside profiles.
     *
     * @throws Exception if a POM cannot be parsed
     */
    @Test
    void childrenDoNotOverrideParentVersions() throws Exception {
        var root = repositoryRoot();
        var parent = readPom(root.resolve("pom.xml"));
        var properties = requiredChild(parent, "properties");
        var versionNames = new HashSet<String>();
        for (var property : children(properties, null)) {
            if (isVersionProperty(property.getTagName())) {
                versionNames.add(property.getTagName());
            }
        }
        for (var module : modules(parent)) {
            var pom = readPom(root.resolve(module).resolve("pom.xml"));
            var parentReference = requiredChild(pom, "parent");
            assertEquals(value(parent, "groupId"), value(parentReference, "groupId"), module);
            assertEquals(value(parent, "artifactId"), value(parentReference, "artifactId"), module);
            assertEquals(value(parent, "version"), value(parentReference, "version"), module);
            for (var context : contexts(pom)) {
                assertTrue(children(context, "version").isEmpty(), module + " declares its own version");
                assertTrue(children(context, "dependencyManagement").isEmpty(),
                        module + " overrides dependency management");
                var build = child(context, "build");
                if (build != null) {
                    assertTrue(children(build, "pluginManagement").isEmpty(), module + " overrides plugin management");
                }
                var localProperties = child(context, "properties");
                if (localProperties != null) {
                    for (var property : children(localProperties, null)) {
                        assertFalse(isVersionProperty(property.getTagName())
                                || versionNames.contains(property.getTagName()),
                                module + " declares version property " + property.getTagName());
                    }
                }
                for (var dependency : childrenOf(context, "dependencies", "dependency")) {
                    assertTrue(children(dependency, "version").isEmpty(),
                            module + " overrides dependency version: " + dependencyKey(dependency));
                }
                for (var plugin : buildAndReportingPlugins(context)) {
                    assertTrue(children(plugin, "version").isEmpty(),
                            module + " overrides plugin version: " + pluginKey(plugin));
                    assertTrue(childrenOf(plugin, "dependencies", "dependency").isEmpty(),
                            module + " declares local plugin dependencies: " + pluginKey(plugin));
                }
            }
        }
    }

    /**
     * Requires each direct child dependency and explicitly declared plugin to
     * have a matching parent management entry.
     *
     * @throws Exception if a POM cannot be parsed
     */
    @Test
    void allChildDeclarationsAreManaged() throws Exception {
        var root = repositoryRoot();
        var parent = readPom(root.resolve("pom.xml"));
        var dependencyKeys = new HashSet<String>();
        for (var dependency : dependencyManagement(parent)) {
            dependencyKeys.add(dependencyKey(dependency));
        }
        var pluginKeys = new HashSet<String>();
        for (var plugin : pluginManagement(parent)) {
            pluginKeys.add(pluginKey(plugin));
        }
        for (var module : modules(parent)) {
            var pom = readPom(root.resolve(module).resolve("pom.xml"));
            for (var context : contexts(pom)) {
                for (var dependency : childrenOf(context, "dependencies", "dependency")) {
                    assertTrue(dependencyKeys.contains(dependencyKey(dependency)),
                            module + " has unmanaged dependency " + dependencyKey(dependency));
                }
                for (var plugin : buildAndReportingPlugins(context)) {
                    assertTrue(pluginKeys.contains(pluginKey(plugin)),
                            module + " has unmanaged plugin " + pluginKey(plugin));
                }
            }
        }
    }

    /**
     * Protects dependency rules and their activation in every child module.
     *
     * @throws Exception if a POM cannot be parsed
     */
    @Test
    void dependencyEnforcementRemainsActive() throws Exception {
        var root = repositoryRoot();
        var parent = readPom(root.resolve("pom.xml"));
        var enforcer = pluginManagement(parent).stream()
                .filter(plugin -> pluginKey(plugin).equals("org.apache.maven.plugins:maven-enforcer-plugin"))
                .findFirst().orElseThrow();
        var execution = childrenOf(enforcer, "executions", "execution").stream()
                .filter(item -> value(item, "id").equals("enforce-build-environment"))
                .findFirst().orElseThrow();
        assertTrue(childrenOf(execution, "goals", "goal").stream()
                .anyMatch(goal -> goal.getTextContent().strip().equals("enforce")));
        assertFalse(value(execution, "phase").equals("none"));
        var rules = requiredChild(requiredChild(execution, "configuration"), "rules");
        for (var name : List.of("dependencyConvergence", "requireUpperBoundDeps")) {
            var rule = requiredChild(rules, name);
            assertTrue(children(rule, "excludes").isEmpty(), name + " contains artifact exclusions");
            assertTrue(children(rule, "includes").isEmpty(), name + " restricts artifact coverage");
            assertFalse(value(rule, "level").equalsIgnoreCase("WARN"), name + " must fail the build");
            var scopes = children(requiredChild(rule, "excludedScopes"), null).stream()
                    .map(Element::getTextContent).map(String::strip).toList();
            assertEquals(List.of("system"), scopes, name + " must check test and provided dependencies");
        }
        for (var module : modules(parent)) {
            var pom = readPom(root.resolve(module).resolve("pom.xml"));
            var active = childrenOf(requiredChild(pom, "build"), "plugins", "plugin").stream()
                    .filter(plugin -> pluginKey(plugin).equals("org.apache.maven.plugins:maven-enforcer-plugin"))
                    .findFirst().orElseThrow(() -> new AssertionError(module + " does not activate Enforcer"));
            assertTrue(children(active, "configuration").isEmpty(), module + " overrides Enforcer configuration");
            assertTrue(children(active, "executions").isEmpty(), module + " overrides Enforcer executions");
        }
    }

    /**
     * Checks a centrally managed version expression.
     *
     * @param declaration dependency or plugin
     * @param properties parent properties
     * @param internalAllowed whether an internal reactor version is permitted
     */
    private static void checkVersionProperty(Element declaration, Element properties, boolean internalAllowed) {
        var version = value(declaration, "version");
        assertTrue(version.matches("\\$\\{[\\w.-]+\\}"), "Version must reference a parent property: "
                + value(declaration, "artifactId"));
        if (internalAllowed && value(declaration, "groupId").equals("com.towermarsh")) {
            assertEquals("${project.version}", version);
        } else {
            var name = version.substring(2, version.length() - 1);
            assertTrue(isVersionProperty(name), "Not a version property: " + name);
            var resolved = value(properties, name);
            assertTrue(resolved.matches("[0-9][0-9A-Za-z._-]*") && !resolved.endsWith("-SNAPSHOT"),
                    "Missing or non-fixed version property: " + name);
        }
    }

    /**
     * Recognises catalogue property names.
     *
     * @param name property name
     * @return whether the property represents a version
     */
    private static boolean isVersionProperty(String name) {
        return name.endsWith(".version") || name.endsWith("-version") || name.equals("version");
    }

    /**
     * Returns a managed dependency key including type and classifier.
     *
     * @param dependency dependency declaration
     * @return Maven management key
     */
    private static String dependencyKey(Element dependency) {
        var group = value(dependency, "groupId");
        if (group.equals("${project.groupId}")) {
            group = "com.towermarsh";
        }
        var type = value(dependency, "type");
        return group + ":" + value(dependency, "artifactId") + ":"
                + (type.isEmpty() ? "jar" : type) + ":" + value(dependency, "classifier");
    }

    /**
     * Returns a Maven plugin management key.
     *
     * @param plugin plugin declaration
     * @return group and artifact key
     */
    private static String pluginKey(Element plugin) {
        var group = value(plugin, "groupId");
        return (group.isEmpty() ? "org.apache.maven.plugins" : group) + ":" + value(plugin, "artifactId");
    }

    /**
     * Returns root dependency management entries.
     *
     * @param parent parent POM
     * @return managed dependencies
     */
    private static List<Element> dependencyManagement(Element parent) {
        return childrenOf(requiredChild(parent, "dependencyManagement"), "dependencies", "dependency");
    }

    /**
     * Returns root build plugin management entries.
     *
     * @param parent parent POM
     * @return managed plugins
     */
    private static List<Element> pluginManagement(Element parent) {
        return childrenOf(requiredChild(requiredChild(parent, "build"), "pluginManagement"), "plugins", "plugin");
    }

    /**
     * Returns explicit build and reporting plugin declarations.
     *
     * @param context project or profile
     * @return declared plugins
     */
    private static List<Element> buildAndReportingPlugins(Element context) {
        var result = new ArrayList<Element>();
        for (var name : List.of("build", "reporting")) {
            var section = child(context, name);
            if (section != null) {
                result.addAll(childrenOf(section, "plugins", "plugin"));
            }
        }
        return result;
    }

    /**
     * Returns a project and all its profile contexts.
     *
     * @param pom source POM
     * @return project and profile elements
     */
    private static List<Element> contexts(Element pom) {
        var result = new ArrayList<Element>();
        result.add(pom);
        result.addAll(childrenOf(pom, "profiles", "profile"));
        return result;
    }

    /**
     * Returns module paths declared in the parent.
     *
     * @param parent parent POM
     * @return reactor module paths
     */
    private static List<String> modules(Element parent) {
        return childrenOf(parent, "modules", "module").stream()
                .map(Element::getTextContent).map(String::strip).toList();
    }

    /**
     * Returns direct children inside a named container.
     *
     * @param parent containing element
     * @param container container name
     * @param name child name
     * @return matching children, or an empty list
     */
    private static List<Element> childrenOf(Element parent, String container, String name) {
        var element = child(parent, container);
        return element == null ? List.of() : children(element, name);
    }

    /**
     * Returns direct element children, ignoring comments and whitespace.
     *
     * @param parent containing element
     * @param name child name, or null for all element children
     * @return matching elements
     */
    private static List<Element> children(Element parent, String name) {
        var result = new ArrayList<Element>();
        var nodes = parent.getChildNodes();
        for (var i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element element && (name == null || name.equals(element.getTagName()))) {
                result.add(element);
            }
        }
        return result;
    }

    /**
     * Returns an optional direct child.
     *
     * @param parent containing element
     * @param name child name
     * @return matching child or null
     */
    private static Element child(Element parent, String name) {
        return children(parent, name).stream().findFirst().orElse(null);
    }

    /**
     * Returns a required direct child.
     *
     * @param parent containing element
     * @param name child name
     * @return required child
     */
    private static Element requiredChild(Element parent, String name) {
        return children(parent, name).stream().findFirst()
                .orElseThrow(() -> new AssertionError("Missing " + name + " under " + parent.getTagName()));
    }

    /**
     * Returns the text of an optional direct child.
     *
     * @param parent containing element
     * @param name child name
     * @return trimmed text, or an empty string
     */
    private static String value(Element parent, String name) {
        var element = child(parent, name);
        return element == null ? "" : element.getTextContent().strip();
    }

    /**
     * Parses local POM XML without external entity or schema access.
     *
     * @param path POM file
     * @return project element
     * @throws IOException when the POM cannot be read
     * @throws SAXException when the POM is invalid XML
     * @throws ParserConfigurationException when secure parsing cannot be
     * configured
     */
    private static Element readPom(Path path) throws IOException, SAXException, ParserConfigurationException {
        var factory = DocumentBuilderFactory.newDefaultInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(path.toFile()).getDocumentElement();
    }

    /**
     * Locates the reactor root from the Maven or NetBeans working directory.
     *
     * @return repository root
     */
    private static Path repositoryRoot() {
        var current = Path.of("").toAbsolutePath().normalize();
        while (current != null && !Files.isRegularFile(current.resolve("opendata-api/pom.xml"))) {
            current = current.getParent();
        }
        assertNotNull(current, "OpenData reactor root was not found");
        return current;
    }
}
