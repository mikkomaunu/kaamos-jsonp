/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;
import jakarta.json.spi.JsonProvider;
import jakarta.json.stream.JsonGenerator;
import jakarta.json.stream.JsonGeneratorFactory;
import jakarta.json.stream.JsonParser;
import jakarta.json.stream.JsonParserFactory;

import java.io.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of Jakarta JSON Processing API provider
 *
 * @author Mikko Maunu
 */
public class JsonProviderImpl extends JsonProvider {

    public static final String OPERATION_VALUE = "value";
    public static final String PATH = "path";
    public static final String OPERATION_FROM = "from";
    public static final String OPERATION_OP = "op";

    private static Map<String, ?> safeConfigCopy(Map<String, ?> config) {
        return config != null ? Map.copyOf(config) : Map.of();
    }

    @Override
    public JsonBuilderFactory createBuilderFactory(Map<String, ?> config) {
        return new JsonBuilderFactoryImpl();
    }

    @Override
    public JsonArrayBuilder createArrayBuilder() {
        return new JsonArrayImplBuilder();
    }

    @Override
    public JsonObjectBuilder createObjectBuilder() {
        return new JsonObjectBuilderImpl();
    }

    @Override
    public JsonObjectBuilder createObjectBuilder(Map<String, ?> map) {
        Objects.requireNonNull(map, "Map cannot be null");
        JsonObjectBuilder builder = new JsonObjectBuilderImpl();
        for (Map.Entry<String, ?> entry : map.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            if (key == null) {
                // Skip null keys as they would cause NullPointerException
                continue;
            }

            switch (value) {
                case null -> builder.addNull(key);
                case String s -> builder.add(key, s);
                case Integer i -> builder.add(key, i);
                case Long l -> builder.add(key, l);
                case Double d -> builder.add(key, d);
                case Boolean b -> builder.add(key, b);
                case JsonValue jv -> builder.add(key, jv);
                default -> builder.add(key, value.toString());
            }
        }
        return builder;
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
    public JsonArrayBuilder createArrayBuilder(Collection<?> collection) {
        Objects.requireNonNull(collection, "Collection cannot be null");

        JsonArrayBuilder builder = new JsonArrayImplBuilder();

        if (collection.isEmpty()) {
            return builder;
        }

        for (Object item : collection) {
            switch (item) {
                case null -> builder.addNull();
                case String s -> builder.add(s);
                case Integer i -> builder.add(i);
                case Long l -> builder.add(l);
                case Double d -> builder.add(d);
                case Boolean b -> builder.add(b);
                case JsonValue jv -> builder.add(jv);
                default -> builder.add(item.toString());
            }
        }

        return builder;
    }

    @Override
    public JsonArrayBuilder createArrayBuilder(JsonArray array) {
        JsonArrayBuilder builder = new JsonArrayImplBuilder();
        for (JsonValue value : array) {
            builder.add(value);
        }
        return builder;
    }

    @Override
    public JsonWriter createWriter(Writer writer) {
        return new JsonWriterImpl(writer);
    }

    @Override
    public JsonWriter createWriter(OutputStream out) {
        return new JsonWriterImpl(out);
    }

    @Override
    public JsonReader createReader(Reader reader) {
        return new JsonReaderImpl(reader);
    }

    @Override
    public JsonReader createReader(InputStream in) {
        try {
            return new JsonReaderImpl(in);
        } catch (IOException e) {
            throw new JsonException("Failed to create reader", e);
        }
    }

    @Override
    public JsonReaderFactory createReaderFactory(Map<String, ?> config) {
        return new JsonReaderImplFactory(safeConfigCopy(config));
    }

    @Override
    public JsonWriterFactory createWriterFactory(Map<String, ?> config) {
        return new JsonWriterImplFactory(safeConfigCopy(config));
    }

    @Override
    public JsonGeneratorFactory createGeneratorFactory(Map<String, ?> config) {
        return new JsonGeneratorImplFactory(safeConfigCopy(config));
    }

    @Override
    public JsonParserFactory createParserFactory(Map<String, ?> config) {
        return new JsonParserImplFactory();
    }

    @Override
    public JsonParser createParser(Reader reader) {
        return new JsonParserImpl(reader);
    }

    @Override
    public JsonParser createParser(InputStream in) {
        try {
            return new JsonParserImpl(in);
        } catch (IOException e) {
            throw new JsonException("Failed to create parser: " + e.getMessage(), e);
        }
    }

    @Override
    public JsonGenerator createGenerator(Writer writer) {
        return new JsonGeneratorImpl(writer);
    }

    @Override
    public JsonGenerator createGenerator(OutputStream out) {
        return new JsonGeneratorImpl(out);
    }

    @Override
    public JsonString createValue(String value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return JsonStringImpl.of(value);
    }

    @Override
    public JsonNumber createValue(int value) {
        return JsonNumberBigInteger.valueOf(BigInteger.valueOf(value));
    }

    @Override
    public JsonNumber createValue(long value) {
        return JsonNumberBigInteger.valueOf(BigInteger.valueOf(value));
    }

    @Override
    public JsonNumber createValue(double value) {
        BigDecimal value1 = BigDecimal.valueOf(value);
        return JsonNumberBigDecimal.of(value1);
    }

    @Override
    public JsonNumber createValue(BigDecimal value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return JsonNumberBigDecimal.of(value);
    }

    @Override
    public JsonNumber createValue(BigInteger value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return JsonNumberBigInteger.valueOf(value);
    }

    @Override
    public JsonNumber createValue(Number value) {
        Objects.requireNonNull(value, "Value cannot be null");
        return switch (value) {
            case BigDecimal bd -> createValue(bd);
            case BigInteger bi -> createValue(bi);
            case Integer i -> createValue(i.intValue());
            case Long l -> createValue(l.longValue());
            case Double d -> createValue(d.doubleValue());
            default -> createValue(new BigDecimal(value.toString()));
        };
    }

    @Override
    public JsonPatchBuilder createPatchBuilder() {
        return new JsonPatchImplBuilder();
    }

    @Override
    public JsonPatchBuilder createPatchBuilder(JsonArray array) {
        // Parse existing patch operations and create builder with them
        JsonPatchBuilder builder = new JsonPatchImplBuilder();

        // Parse each operation in the array and add to builder
        for (int i = 0; i < array.size(); i++) {
            JsonObject operation = array.getJsonObject(i);
            String op = operation.getString(OPERATION_OP);
            JsonPatch.Operation opEnum = JsonPatch.Operation.fromOperationName(op);
            String path = operation.getString(PATH);

            switch (opEnum) {
                case ADD -> builder.add(path, operation.get(OPERATION_VALUE));
                case REMOVE -> builder.remove(path);
                case REPLACE -> builder.replace(path, operation.get(OPERATION_VALUE));
                case MOVE -> builder.move(path, operation.getString(OPERATION_FROM));
                case COPY -> builder.copy(path, operation.getString(OPERATION_FROM));
                case TEST -> builder.test(path, operation.get(OPERATION_VALUE));
            }
        }

        return builder;
    }

    @Override
    public JsonPatch createPatch(JsonArray array) {
        return new JsonPatchImpl(array);
    }

    @Override
    public JsonPointer createPointer(String jsonPointer) {
        return new JsonPointerImpl(jsonPointer);
    }

    @Override
    public JsonPatch createDiff(JsonStructure source, JsonStructure target) {
        JsonArrayBuilder arrayBuilder = Json.createArrayBuilder();

        // Simple diff implementation - only handle root level differences
        if (source instanceof JsonObject sourceObj && target instanceof JsonObject targetObj) {

            // Check for added/modified fields
            for (String key : targetObj.keySet()) {
                if (!sourceObj.containsKey(key)) {
                    // Field added
                    arrayBuilder.add(Json.createObjectBuilder().add(OPERATION_OP, "add").add(PATH, "/" + key).add(OPERATION_VALUE,
                            targetObj.get(key)));
                } else if (!sourceObj.get(key).equals(targetObj.get(key))) {
                    // Field modified
                    arrayBuilder.add(Json.createObjectBuilder().add(OPERATION_OP, "replace").add(PATH, "/" + key).add(OPERATION_VALUE,
                            targetObj.get(key)));
                }
            }

            // Check for removed fields
            for (String key : sourceObj.keySet()) {
                if (!targetObj.containsKey(key)) {
                    // Field removed
                    arrayBuilder.add(Json.createObjectBuilder().add(OPERATION_OP, "remove").add(PATH, "/" + key));
                }
            }
        }

        return new JsonPatchImpl(arrayBuilder.build());
    }

    @Override
    public JsonMergePatch createMergePatch(JsonValue patch) {
        return new JsonMergePatchImpl(patch);
    }

    @Override
    public JsonMergePatch createMergeDiff(JsonValue source, JsonValue target) {
        return new JsonMergeDiffImpl(source, target);
    }
}
