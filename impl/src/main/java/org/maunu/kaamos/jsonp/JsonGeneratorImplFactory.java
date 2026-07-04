/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.stream.JsonGenerator;
import jakarta.json.stream.JsonGeneratorFactory;

import java.io.OutputStream;
import java.io.Writer;
import java.nio.charset.Charset;

import java.util.Map;

/**
 * Implementation of JsonGeneratorFactory interface.
 *
 * @author Mikko Maunu
 */
class JsonGeneratorImplFactory implements JsonGeneratorFactory {
    private final Map<String, ?> config;

    public JsonGeneratorImplFactory(Map<String, ?> config) {
        this.config = config != null ? config : Map.of();
    }

    private boolean isPrettyPrintingEnabled() {
        return Boolean.TRUE.equals(config.get(JsonGenerator.PRETTY_PRINTING));
    }

    @Override
    public JsonGenerator createGenerator(Writer writer) {
        boolean prettyPrinting = isPrettyPrintingEnabled();
        return new JsonGeneratorImpl(writer, prettyPrinting);
    }

    @Override
    public JsonGenerator createGenerator(OutputStream out) {
        boolean prettyPrinting = isPrettyPrintingEnabled();
        return new JsonGeneratorImpl(out, prettyPrinting);
    }

    @Override
    public JsonGenerator createGenerator(OutputStream out, Charset charset) {
        boolean prettyPrinting = isPrettyPrintingEnabled();
        return new JsonGeneratorImpl(out, charset, prettyPrinting);
    }

    @Override
    public Map<String, ?> getConfigInUse() {
        if (config.containsKey(JsonGenerator.PRETTY_PRINTING)) {
            return Map.of(JsonGenerator.PRETTY_PRINTING, config.get(JsonGenerator.PRETTY_PRINTING));
        }
        return Map.of();
    }
}
