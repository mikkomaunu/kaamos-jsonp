/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonArray;
import jakarta.json.JsonException;
import jakarta.json.JsonObject;
import jakarta.json.stream.JsonParser;
import jakarta.json.stream.JsonParserFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.Charset;
import java.util.Map;

/**
 * Implementation of JsonParserFactory interface.
 *
 * @author Mikko Maunu
 */
class JsonParserImplFactory implements JsonParserFactory {
    @Override
    public JsonParser createParser(Reader reader) {
        return new JsonParserImpl(reader);
    }

    @Override
    public JsonParser createParser(InputStream in) {
        try {
            return new JsonParserImpl(in);
        } catch (IOException e) {
            throw new JsonException("Failed to create parser", e);
        }
    }

    @Override
    public JsonParser createParser(InputStream in, Charset charset) {
        try {
            return new JsonParserImpl(in, charset);
        } catch (IOException e) {
            throw new JsonException("Failed to create parser with charset: " + e.getMessage(), e);
        }
    }

    @Override
    public JsonParser createParser(JsonArray array) {
        return new JsonParserImpl(array);
    }

    @Override
    public JsonParser createParser(JsonObject object) {
        return new JsonParserImpl(object);
    }

    @Override
    public Map<String, ?> getConfigInUse() {
        // This implementation does not support any provider-specific configuration.
        // The returned map is always empty.
        return Map.of();
    }
}
