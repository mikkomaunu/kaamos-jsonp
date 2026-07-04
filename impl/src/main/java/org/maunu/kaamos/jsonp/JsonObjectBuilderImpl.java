/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonValue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of JsonObjectBuilder interface.
 *
 * @author Mikko Maunu
 */
class JsonObjectBuilderImpl implements JsonObjectBuilder {
    private static final String NAME_CANNOT_BE_NULL = "Name cannot be null";
    private static final String VALUE_CANNOT_BE_NULL = "Value cannot be null";
    private static final String BUILDER_CANNOT_BE_NULL = "Builder cannot be null";

    private final Map<String, JsonValue> fields = new LinkedHashMap<>();

    @Override
    public JsonObjectBuilder add(String name, JsonValue value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        Objects.requireNonNull(value, VALUE_CANNOT_BE_NULL);
        fields.put(name, value);
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, String value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        Objects.requireNonNull(value, VALUE_CANNOT_BE_NULL);
        fields.put(name, JsonStringImpl.of(value));
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, BigInteger value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        Objects.requireNonNull(value, VALUE_CANNOT_BE_NULL);
        fields.put(name, JsonNumberBigInteger.valueOf(value));
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, BigDecimal value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        Objects.requireNonNull(value, VALUE_CANNOT_BE_NULL);
        fields.put(name, JsonNumberBigDecimal.of(value));
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, int value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        fields.put(name, JsonNumberInt.of(value));
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, long value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        fields.put(name, JsonNumberLong.of(value));
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, double value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        fields.put(name, JsonNumberBigDecimal.of(value));
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, boolean value) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        fields.put(name, value ? JsonValue.TRUE : JsonValue.FALSE);
        return this;
    }

    @Override
    public JsonObjectBuilder addNull(String name) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        fields.put(name, JsonValue.NULL);
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, JsonObjectBuilder builder) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        Objects.requireNonNull(builder, BUILDER_CANNOT_BE_NULL);
        fields.put(name, builder.build());
        return this;
    }

    @Override
    public JsonObjectBuilder add(String name, JsonArrayBuilder builder) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        Objects.requireNonNull(builder, BUILDER_CANNOT_BE_NULL);
        fields.put(name, builder.build());
        return this;
    }

    @Override
    public JsonObjectBuilder addAll(JsonObjectBuilder builder) {
        Objects.requireNonNull(builder, BUILDER_CANNOT_BE_NULL);
        JsonObject object = builder.build();
        for (Map.Entry<String, JsonValue> entry : object.entrySet()) {
            fields.put(entry.getKey(), entry.getValue());
        }
        return this;
    }

    @Override
    public JsonObjectBuilder remove(String name) {
        Objects.requireNonNull(name, NAME_CANNOT_BE_NULL);
        fields.remove(name);
        return this;
    }

    @Override
    public JsonObject build() {
        if (fields.isEmpty()) {
            return JsonValue.EMPTY_JSON_OBJECT;
        }
        JsonObject result = JsonObjectImpl.of(new LinkedHashMap<>(fields));
        fields.clear();
        return result;
    }

}
