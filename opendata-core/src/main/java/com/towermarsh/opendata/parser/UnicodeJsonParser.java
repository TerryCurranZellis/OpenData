/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.SerializableString;
import com.fasterxml.jackson.core.util.JsonParserDelegate;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.io.IOException;

/**
 * Validates decoded JSON string values and property names during token
 * advancement, including escaped surrogates and skipped nested values. Numeric
 * tokens are delegated unchanged, without tree conversion.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
final class UnicodeJsonParser extends JsonParserDelegate {

    /**
     * Wraps a new, unadvanced parser and owns its close operation.
     *
     * @param parser underlying Jackson parser
     */
    UnicodeJsonParser(JsonParser parser) {
        super(parser);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonToken nextToken() throws IOException {
        var token = super.nextToken();
        if (token == JsonToken.FIELD_NAME || token == JsonToken.VALUE_STRING) {
            try {
                UnicodeText.requireWellFormed(getText(), "JSON text");
            } catch (IllegalArgumentException exception) {
                throw new IOException("JSON contains an unpaired Unicode surrogate", exception);
            }
        }
        return token;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonToken nextValue() throws IOException {
        var token = nextToken();
        return token == JsonToken.FIELD_NAME ? nextToken() : token;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String nextFieldName() throws IOException {
        return nextToken() == JsonToken.FIELD_NAME ? getText() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean nextFieldName(SerializableString name) throws IOException {
        return nextToken() == JsonToken.FIELD_NAME && name.getValue().equals(getText());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String nextTextValue() throws IOException {
        return nextToken() == JsonToken.VALUE_STRING ? getText() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int nextIntValue(int defaultValue) throws IOException {
        return nextToken() == JsonToken.VALUE_NUMBER_INT ? getIntValue() : defaultValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long nextLongValue(long defaultValue) throws IOException {
        return nextToken() == JsonToken.VALUE_NUMBER_INT ? getLongValue() : defaultValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean nextBooleanValue() throws IOException {
        return switch (nextToken()) {
            case VALUE_TRUE ->
                Boolean.TRUE;
            case VALUE_FALSE ->
                Boolean.FALSE;
            case null, default ->
                null;
        };
    }

    /**
     * Skips nested tokens through the validating path rather than allowing the
     * underlying parser to skip potentially malformed decoded strings.
     *
     * @return this parser at the matching end token, or unchanged for a scalar
     * @throws IOException if input is invalid or unexpectedly ends
     */
    @Override
    public JsonParser skipChildren() throws IOException {
        if (currentToken() != JsonToken.START_OBJECT && currentToken() != JsonToken.START_ARRAY) {
            return this;
        }
        var depth = 1;
        while (depth > 0) {
            var token = nextToken();
            if (token == null) {
                throw new IOException("Unexpected end of JSON container");
            }
            if (token.isStructStart()) {
                depth++;
            } else if (token.isStructEnd()) {
                depth--;
            }
        }
        return this;
    }
}
