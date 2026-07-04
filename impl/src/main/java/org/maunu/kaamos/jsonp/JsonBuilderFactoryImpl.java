/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of JsonBuilderFactory interface.
 *
 * @author Mikko Maunu
 */
class JsonBuilderFactoryImpl implements JsonBuilderFactory {

    @Override
    public JsonObjectBuilder createObjectBuilder() {
        return new JsonObjectBuilderImpl();
    }

    @Override
    public JsonArrayBuilder createArrayBuilder() {
        return new JsonArrayImplBuilder();
    }

    @Override
    public JsonObjectBuilder createObjectBuilder(JsonObject object) {
        Objects.requireNonNull(object, "JsonObject cannot be null");
        JsonObjectBuilder builder = new JsonObjectBuilderImpl();
        for (Map.Entry<String, JsonValue> entry : object.entrySet()) {
            builder.add(entry.getKey(), entry.getValue());
        }
        return builder;
    }

    @Override
    public JsonObjectBuilder createObjectBuilder(Map<String, Object> map) {
        Objects.requireNonNull(map, "Map cannot be null");
        JsonObjectBuilder builder = new JsonObjectBuilderImpl();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String name = entry.getKey();
            Object value = entry.getValue();

            switch (value) {
                case null -> builder.addNull(name);
                case String s -> builder.add(name, s);
                case Integer i -> builder.add(name, i);
                case Long l -> builder.add(name, l);
                case Double v -> builder.add(name, v);
                case Boolean b -> builder.add(name, b);
                case JsonValue jsonValue -> builder.add(name, jsonValue);
                default -> builder.add(name, value.toString());
            }
        }
        return builder;
    }

    @Override
    public JsonArrayBuilder createArrayBuilder(Collection<?> collection) {
        JsonArrayBuilder builder = new JsonArrayImplBuilder();
        for (Object item : collection) {
            switch (item) {
                case null -> builder.addNull();
                case String s -> builder.add(s);
                case Integer i -> builder.add(i);
                case Long l -> builder.add(l);
                case Double v -> builder.add(v);
                case Boolean b -> builder.add(b);
                case JsonValue jsonValue -> builder.add(jsonValue);
                default -> builder.add(item.toString());
            }
        }
        return builder;
    }

    @Override
    public JsonArrayBuilder createArrayBuilder(JsonArray array) {
        Objects.requireNonNull(array, "JsonArray cannot be null");
        JsonArrayBuilder builder = new JsonArrayImplBuilder();
        for (JsonValue value : array) {
            builder.add(value);
        }
        return builder;
    }

    @Override
    public Map<String, ?> getConfigInUse() {
        return Map.of();
    }
}
