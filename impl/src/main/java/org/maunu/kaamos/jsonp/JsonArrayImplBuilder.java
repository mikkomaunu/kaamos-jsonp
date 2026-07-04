/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;

/**
 * Implementation of {@link JsonArrayBuilder} interface.
 *
 * <p>This class provides a builder for creating {@link JsonArray} instances.
 * The builder is not thread-safe and should not be used from multiple threads.
 *
 * @author Mikko Maunu
 */
class JsonArrayImplBuilder implements JsonArrayBuilder {
    private final List<JsonValue> elements = new ArrayList<>();

    private JsonValue convertToImplementationValue(JsonValue value) {
        if (value == null) {
            return JsonValue.NULL;
        }

        return switch (value.getValueType()) {
            case STRING -> JsonStringImpl.of(((jakarta.json.JsonString) value).getString());
            case NUMBER -> {
                BigDecimal value1 = ((JsonNumber) value).bigDecimalValue();
                yield JsonNumberBigDecimal.of(value1);
            }
            case TRUE -> JsonValue.TRUE;
            case FALSE -> JsonValue.FALSE;
            case NULL -> JsonValue.NULL;
            case OBJECT -> {
                // For objects, we need to create a new JsonObjectImpl from the existing object
                jakarta.json.JsonObject obj = (jakarta.json.JsonObject) value;
                if (obj.isEmpty()) {
                    yield JsonValue.EMPTY_JSON_OBJECT;
                }
                LinkedHashMap<String, JsonValue> fields = new java.util.LinkedHashMap<>();
                for (Map.Entry<String, JsonValue> entry : obj.entrySet()) {
                    fields.put(entry.getKey(), convertToImplementationValue(entry.getValue()));
                }
                yield JsonObjectImpl.of(fields);
            }
            case ARRAY -> {
                // For arrays, we need to create a new JsonArrayImpl from the existing array
                jakarta.json.JsonArray arr = (jakarta.json.JsonArray) value;
                List<JsonValue> arrayElements = new ArrayList<>();
                for (JsonValue element : arr) {
                    arrayElements.add(convertToImplementationValue(element));
                }
                yield JsonArrayImpl.of(arrayElements);
            }
        };
    }

    private JsonArrayBuilder addValue(JsonValue value) {
        Objects.requireNonNull(value, "Value cannot be null");
        elements.add(value);
        return this;
    }

    private JsonArrayBuilder addValueAtIndex(int index, JsonValue value) {
        Objects.requireNonNull(value, "Value cannot be null");
        elements.add(index, value);
        return this;
    }

    private JsonArrayBuilder setValueAtIndex(int index, JsonValue value) {
        Objects.requireNonNull(value, "Value cannot be null");
        elements.set(index, value);
        return this;
    }

    private JsonValue createNumberValue(BigInteger value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return JsonNumberBigInteger.valueOf(value);
    }

    private JsonValue createNumberValue(BigDecimal value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return JsonNumberBigDecimal.of(value);
    }

    private JsonValue createNumberValue(long value) {
        return JsonNumberLong.of(value);
    }

    private JsonValue createNumberValue(double value) {
        return JsonNumberBigDecimal.of(value);
    }

    @Override
    public JsonArrayBuilder add(JsonValue value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return addValue(convertToImplementationValue(value));
    }

    @Override
    public JsonArrayBuilder add(String value) {
        return addValue(JsonStringImpl.of(value));
    }

    @Override
    public JsonArrayBuilder add(BigInteger value) {
        return addValue(createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(BigDecimal value) {
        return addValue(createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(int value) {
        return addValue(createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(long value) {
        return addValue(createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(double value) {
        return addValue(createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(boolean value) {
        elements.add(value ? jakarta.json.JsonValue.TRUE : jakarta.json.JsonValue.FALSE);
        return this;
    }

    @Override
    public JsonArrayBuilder addNull() {
        elements.add(JsonValue.NULL);
        return this;
    }

    @Override
    public JsonArrayBuilder add(JsonObjectBuilder builder) {
        return addValue(builder.build());
    }

    @Override
    public JsonArrayBuilder add(JsonArrayBuilder builder) {
        return addValue(builder.build());
    }

    @Override
    public JsonArrayBuilder addAll(JsonArrayBuilder builder) {
        JsonArray array = builder.build();
        elements.addAll(array);
        return this;
    }

    @Override
    public JsonArrayBuilder add(int index, JsonValue value) {
        Objects.requireNonNull(value, "Value cannot be null");
        // Convert the JsonValue to implementation
        return addValueAtIndex(index, convertToImplementationValue(value));
    }

    @Override
    public JsonArrayBuilder add(int index, String value) {
        return addValueAtIndex(index, JsonStringImpl.of(value));
    }

    @Override
    public JsonArrayBuilder add(int index, BigDecimal value) {
        return addValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(int index, BigInteger value) {
        return addValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(int index, int value) {
        return addValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(int index, long value) {
        return addValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(int index, double value) {
        return addValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder add(int index, boolean value) {
        return addValueAtIndex(index, value ? jakarta.json.JsonValue.TRUE : jakarta.json.JsonValue.FALSE);
    }

    @Override
    public JsonArrayBuilder add(int index, JsonObjectBuilder builder) {
        Objects.requireNonNull(builder, "Builder cannot be null");
        return addValueAtIndex(index, builder.build());
    }

    @Override
    public JsonArrayBuilder add(int index, JsonArrayBuilder builder) {
        Objects.requireNonNull(builder, "Builder cannot be null");
        return addValueAtIndex(index, builder.build());
    }

    @Override
    public JsonArrayBuilder set(int index, JsonValue value) {
        Objects.requireNonNull(value, "Value cannot be null");
        // Convert the JsonValue to implementation
        return setValueAtIndex(index, convertToImplementationValue(value));
    }

    @Override
    public JsonArrayBuilder set(int index, String value) {
        return setValueAtIndex(index, JsonStringImpl.of(value));
    }

    @Override
    public JsonArrayBuilder set(int index, BigDecimal value) {
        return setValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder set(int index, BigInteger value) {
        return setValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder set(int index, int value) {
        return setValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder set(int index, long value) {
        return setValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder set(int index, double value) {
        return setValueAtIndex(index, createNumberValue(value));
    }

    @Override
    public JsonArrayBuilder set(int index, boolean value) {
        return setValueAtIndex(index, value ? jakarta.json.JsonValue.TRUE : jakarta.json.JsonValue.FALSE);
    }

    @Override
    public JsonArrayBuilder set(int index, JsonObjectBuilder builder) {
        Objects.requireNonNull(builder, "Builder cannot be null");
        return setValueAtIndex(index, builder.build());
    }

    @Override
    public JsonArrayBuilder set(int index, JsonArrayBuilder builder) {
        Objects.requireNonNull(builder, "Builder cannot be null");
        return setValueAtIndex(index, builder.build());
    }

    @Override
    public JsonArrayBuilder remove(int index) {
        if (index < 0 || index >= elements.size()) {
            throw new IndexOutOfBoundsException(index);
        }
        elements.remove(index);
        return this;
    }

    @Override
    public JsonArray build() {
        return JsonArrayImpl.of(new ArrayList<>(elements));
    }
}
