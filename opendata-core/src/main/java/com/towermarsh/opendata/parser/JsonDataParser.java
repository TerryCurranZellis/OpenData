/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.foundation.TextEncoding;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.parsing.JsonValue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Core JSON dataset parser supporting typed documents, lists and dynamic
 * values. File inputs require strict UTF-8 with an optional initial BOM.
 * Trailing documents and unpaired surrogates in decoded strings or names are
 * rejected. The configured mapper is shared safely across concurrent plugin
 * runs.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class JsonDataParser implements DataParser<Map<String, String>>, JsonParserService {

    /**
     * Preserves array ordering and explicit null elements.
     *
     * @param <T> element type
     * @param records parsed array
     * @return unmodifiable list
     * @throws IOException if the JSON root is null instead of an array
     */
    private static <T> List<T> immutableRecords(List<T> records) throws IOException {
        if (records == null) {
            throw new IOException("Expected a JSON array, not null");
        }
        return Collections.unmodifiableList(records);
    }

    /**
     * Configured Jackson mapper shared across parsing operations.
     */
    private final ObjectMapper mapper = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    /**
     * Creates a JSON parser using default mapping rules.
     */
    public JsonDataParser() {
        // Configure the mapper before any reads.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Map<String, String>> parse(Path file) throws ImportException {
        try (var input
                = Files.newInputStream(file); var reader
                = TextEncoding.utf8Reader(input); var parser
                = new UnicodeJsonParser(mapper.getFactory().createParser(reader))) {
            return mapper.readValue(parser, new TypeReference<List<Map<String, String>>>() {
            });
        } catch (IOException exception) {
            throw new ImportException("Unable to parse JSON file", exception);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> T readDocument(Path file, Class<T> type) throws IOException {
        try (var input
                = Files.newInputStream(Objects.requireNonNull(file, "file")); var reader
                = TextEncoding.utf8Reader(input); var parser
                = new UnicodeJsonParser(mapper.getFactory().createParser(reader))) {
            return mapper.readValue(parser, type);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> T readDocument(String json, Class<T> type) throws IOException {
        try (var parser = new UnicodeJsonParser(mapper.getFactory().createParser(json))) {
            return mapper.readValue(parser, type);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> List<T> readList(Path file, Class<T> type) throws IOException {
        try (var input
                = Files.newInputStream(Objects.requireNonNull(file, "file")); var reader
                = TextEncoding.utf8Reader(input); var parser
                = new UnicodeJsonParser(mapper.getFactory().createParser(reader))) {
            List<T> records = mapper.readValue(parser, mapper.getTypeFactory().constructCollectionType(List.class, type));
            return immutableRecords(records);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> List<T> readList(String json, Class<T> type) throws IOException {
        try (var parser = new UnicodeJsonParser(mapper.getFactory().createParser(json))) {
            List<T> records = mapper.readValue(parser, mapper.getTypeFactory().constructCollectionType(List.class, type));
            return immutableRecords(records);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonValue readTree(String json) throws IOException {
        try (var parser = new UnicodeJsonParser(mapper.getFactory().createParser(json))) {
            JsonNode node = mapper.readTree(parser);
            if (node == null || node.isMissingNode()) {
                throw new IOException("JSON response does not contain a document");
            }
            return new JacksonValue(node);
        }
    }

    /**
     * Internal adapter; no mutable Jackson node is exposed.
     */
    private static final class JacksonValue implements JsonValue {

        /**
         * Encapsulated Jackson node backing this detached JSON value.
         */
        private final JsonNode node;

        /**
         * Creates a framework value wrapping a Jackson node.
         *
         * @param node underlying JSON node
         */
        private JacksonValue(JsonNode node) {
            this.node = node;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public JsonValue field(String name) {
            return new JacksonValue(node.path(name));
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String text(String fallback) {
            return node.asText(fallback);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public boolean booleanValue(boolean fallback) {
            return node.asBoolean(fallback);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public List<JsonValue> elements() {
            var values = new ArrayList<JsonValue>();
            for (var child : node) {
                values.add(new JacksonValue(child));
            }
            return List.copyOf(values);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String json() {
            return node.toString();
        }
    }
}
