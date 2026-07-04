/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonConfig;
import jakarta.json.JsonException;
import jakarta.json.JsonReader;
import jakarta.json.JsonReaderFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.Charset;
import java.util.Map;

/**
 * @author Mikko Maunu
 */
class JsonReaderImplFactory implements JsonReaderFactory {
    private final Map<String, ?> config;

    public JsonReaderImplFactory(Map<String, ?> config) {
        this.config = config != null ? config : Map.of();
    }

    @Override
    public JsonReader createReader(Reader reader) {
        return new JsonReaderImpl(reader, config);
    }

    @Override
    public JsonReader createReader(InputStream in) {
        try {
            return new JsonReaderImpl(in, config);
        } catch (IOException e) {
            throw new JsonException("Failed to create reader", e);
        }
    }

    @Override
    public JsonReader createReader(InputStream in, Charset charset) {
        try {
            return new JsonReaderImpl(in, charset, config);
        } catch (IOException e) {
            throw new JsonException("Failed to create reader", e);
        }
    }

    @Override
    public Map<String, ?> getConfigInUse() {
        // Only return supported configuration properties
        // Currently only supports JsonConfig.KEY_STRATEGY
        if (config == null || config.isEmpty()) {
            return Map.of();
        }

        // Check if KEY_STRATEGY is present and supported
        if (config.containsKey(JsonConfig.KEY_STRATEGY)) {
            // Only KEY_STRATEGY is supported, return immutable map with just that property
            return Map.of(JsonConfig.KEY_STRATEGY, config.get(JsonConfig.KEY_STRATEGY));
        }

        // No supported properties found, return empty immutable map
        return Map.of();
    }
}
