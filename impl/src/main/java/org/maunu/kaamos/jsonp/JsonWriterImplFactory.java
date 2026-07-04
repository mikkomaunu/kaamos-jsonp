/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonWriter;
import jakarta.json.JsonWriterFactory;
import jakarta.json.stream.JsonGenerator;

import java.io.OutputStream;
import java.io.Writer;
import java.nio.charset.Charset;

import java.util.Map;

/**
 * Implementation of JsonWriterFactory interface.
 *
 * @author Mikko Maunu
 */
class JsonWriterImplFactory implements JsonWriterFactory {
    private final Map<String, ?> config;

    public JsonWriterImplFactory(Map<String, ?> config) {
        this.config = config != null ? config : Map.of();
    }

    private boolean isPrettyPrintingEnabled() {
        return Boolean.TRUE.equals(config.get(JsonGenerator.PRETTY_PRINTING));
    }

    @Override
    public JsonWriter createWriter(Writer writer) {
        return new JsonWriterImpl(writer, isPrettyPrintingEnabled());
    }

    @Override
    public JsonWriter createWriter(OutputStream out) {
        return new JsonWriterImpl(out, isPrettyPrintingEnabled());
    }

    @Override
    public JsonWriter createWriter(OutputStream out, Charset charset) {
        return new JsonWriterImpl(out, charset, isPrettyPrintingEnabled());
    }

    @Override
    public Map<String, ?> getConfigInUse() {
        if (config.containsKey(JsonGenerator.PRETTY_PRINTING)) {
            return Map.of(JsonGenerator.PRETTY_PRINTING, config.get(JsonGenerator.PRETTY_PRINTING));
        }
        return Map.of();
    }
}