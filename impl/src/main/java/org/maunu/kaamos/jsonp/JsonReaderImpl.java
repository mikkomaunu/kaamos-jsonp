/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;
import jakarta.json.stream.JsonLocation;
import jakarta.json.stream.JsonParser;
import jakarta.json.stream.JsonParsingException;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.util.*;

/**
 * Key strategy for handling duplicate keys in JSON objects.
 */
enum KeyStrategy {
    /**
     * Use the first occurrence of a duplicate key
     */
    FIRST,
    /**
     * Use the last occurrence of a duplicate key
     */
    LAST,
    /**
     * Throw an exception when duplicate keys are encountered
     */
    NONE
}

/**
 * Implementation of JsonReader for parsing JSON from input sources. Simplified implementation with proper parser state
 * management.
 *
 * @author Mikko Maunu
 */
class JsonReaderImpl implements JsonReader {
    private final JsonParserImpl parser;
    private final KeyStrategy keyStrategy;
    private boolean contentConsumed = false;
    private boolean valueRead = false;

    /**
     * Creates a new JsonReader from a Reader.
     *
     * @param reader the Reader to read JSON from
     * @throws NullPointerException if reader is null
     */
    public JsonReaderImpl(Reader reader) {
        this(reader, Map.of());
    }

    /**
     * Creates a new JsonReader from a Reader with configuration.
     *
     * @param reader the Reader to read JSON from
     * @param config configuration map
     * @throws NullPointerException if reader is null
     */
    public JsonReaderImpl(Reader reader, Map<String, ?> config) {
        Objects.requireNonNull(reader, "Reader cannot be null");
        this.parser = new JsonParserImpl(reader);
        this.keyStrategy = parseKeyStrategy(config);
    }

    public JsonReaderImpl(InputStream in, Map<String, ?> config) throws IOException {
        this.parser = new JsonParserImpl(in);
        this.keyStrategy = parseKeyStrategy(config);
    }

    public JsonReaderImpl(InputStream in) throws IOException {
        this(in, Map.of());
    }

    public JsonReaderImpl(InputStream in, Charset charset, Map<String, ?> config) throws IOException {
        this.parser = new JsonParserImpl(in, charset);
        this.keyStrategy = parseKeyStrategy(config);
    }

    @Override
    public JsonStructure read() {
        parser.ensureOpen();
        if (contentConsumed) {
            throw new IllegalStateException("Content has already been read");
        }
        if (!parser.hasNext()) {
            throw new JsonException("No content to read");
        }

        JsonParser.Event event = parser.next();
        if (event == JsonParser.Event.START_OBJECT) {
            JsonStructure result = parseObject();
            // Check for trailing content after the object ends
            checkForTrailingContent();
            contentConsumed = true;
            return result;
        } else if (event == JsonParser.Event.START_ARRAY) {
            JsonStructure result = parseArray();
            // Check for trailing content after the array ends
            checkForTrailingContent();
            contentConsumed = true;
            return result;
        }
        throw new JsonException("Expected JSON object or array, got: " + event);
    }

    @Override
    public JsonObject readObject() {
        parser.ensureOpen();
        if (contentConsumed) {
            throw new IllegalStateException("Content has already been read");
        }
        if (!parser.hasNext()) {
            throw new JsonException("No content to read");
        }

        JsonParser.Event event = parser.next();
        if (event != JsonParser.Event.START_OBJECT) {
            throw new JsonException("Expected START_OBJECT, got: " + event);
        }

        JsonObject result = parseObject();
        contentConsumed = true;
        return result;
    }

    @Override
    public JsonArray readArray() {
        parser.ensureOpen();
        if (contentConsumed) {
            throw new IllegalStateException("Content has already been read");
        }
        if (!parser.hasNext()) {
            throw new JsonException("No content to read");
        }

        JsonParser.Event event = parser.next();
        if (event != JsonParser.Event.START_ARRAY) {
            throw new JsonException("Expected START_ARRAY, got: " + event);
        }

        JsonArray result = parseArray();
        contentConsumed = true;
        return result;
    }

    @Override
    public JsonValue readValue() {
        if (valueRead) {
            throw new IllegalStateException("readValue() can only be called once");
        }
        if (!parser.hasNext()) {
            throw new JsonException("No content to read");
        }

        valueRead = true;
        return parseValue();
    }

    private JsonObject parseObject() {
        LinkedHashMap<String, JsonValue> fields = new LinkedHashMap<>(16);
        Set<String> seenKeys = keyStrategy == KeyStrategy.NONE ? new HashSet<>(8) : null;

        while (parser.hasNext()) {
            JsonParser.Event event = parser.next();

            if (event == JsonParser.Event.END_OBJECT) {
                break;
            }

            if (event == JsonParser.Event.KEY_NAME) {
                String key = parser.getString();

                // Handle duplicate key strategy
                if (keyStrategy == KeyStrategy.NONE) {
                    if (seenKeys.contains(key)) {
                        throw new JsonException("Duplicate key: '" + key + "'");
                    }
                    seenKeys.add(key);
                    JsonValue value = parseValue();
                    fields.put(key, value);
                } else if (keyStrategy == KeyStrategy.FIRST) {
                    // Only add the key if it hasn't been seen before
                    if (!fields.containsKey(key)) {
                        JsonValue value = parseValue();
                        fields.put(key, value);
                    } else {
                        // Skip the value for duplicate keys
                        parseValue(); // Consume the value but don't store it
                    }
                } else {
                    // KeyStrategy.LAST - default behavior, always use the last value
                    JsonValue value = parseValue();
                    fields.put(key, value);
                }
            }
            // parseValue() consumes events up to the next structural event
            // The loop continues naturally
        }

        return fields.isEmpty() ? JsonValue.EMPTY_JSON_OBJECT : JsonObjectImpl.of(fields);
    }

    private JsonArray parseArray() {
        List<JsonValue> elements = new ArrayList<>(8);

        while (parser.hasNext()) {
            JsonParser.Event event = parser.next();

            if (event == JsonParser.Event.END_ARRAY) {
                break;
            }

            // Handle the event appropriately based on what we encountered
            elements.add(handleArrayEvent(event));
        }

        return JsonArrayImpl.of(elements);
    }

    private JsonValue handleArrayEvent(JsonParser.Event event) {
        return switch (event) {
            case VALUE_STRING -> JsonStringImpl.of(parser.getString());
            case VALUE_NUMBER -> parseNumber();
            case VALUE_TRUE -> JsonValue.TRUE;
            case VALUE_FALSE -> JsonValue.FALSE;
            case VALUE_NULL -> JsonValue.NULL;
            case START_OBJECT -> parseObject();
            case START_ARRAY -> parseArray();
            default -> throw new JsonParsingException("Unexpected JSON event in array: " + event, parser.getLocation());
        };
    }

    private JsonValue parseValue() {
        if (!parser.hasNext()) {
            throw new JsonException("No more JSON values to read");
        }

        JsonParser.Event event = parser.next();
        return switch (event) {
            case START_OBJECT -> parseObject();
            case START_ARRAY -> parseArray();
            case VALUE_STRING -> JsonStringImpl.of(parser.getString());
            case VALUE_NUMBER -> parseNumber();
            case VALUE_TRUE -> JsonValue.TRUE;
            case VALUE_FALSE -> JsonValue.FALSE;
            case VALUE_NULL -> JsonValue.NULL;
            default -> throw new JsonParsingException("Unexpected JSON event: " + event, parser.getLocation());
        };
    }

    /**
     * Checks for trailing content after a JSON structure ends. According to JSON specification, top-level structures
     * should not have trailing content. Throws JsonParsingException if non-whitespace content is found after the
     * structure.
     */
    private void checkForTrailingContent() {
        // If there are more events after the structure ends, it's invalid JSON
        if (parser.hasNext()) {
            throw new JsonParsingException("Unexpected content after JSON structure", new SimpleLocation());
        }
    }

    private KeyStrategy parseKeyStrategy(Map<String, ?> config) {
        if (config == null || config.isEmpty()) {
            return KeyStrategy.LAST; // Default behavior
        }

        Object strategyObj = config.get(JsonConfig.KEY_STRATEGY);

        if (strategyObj instanceof JsonConfig.KeyStrategy) {
            return switch (((JsonConfig.KeyStrategy) strategyObj)) {
                case FIRST -> KeyStrategy.FIRST;
                case LAST -> KeyStrategy.LAST;
                case NONE -> KeyStrategy.NONE;
            };
        } else if (strategyObj instanceof String) {
            String strategy = ((String) strategyObj).toUpperCase();
            return switch (strategy) {
                case "FIRST" -> KeyStrategy.FIRST;
                case "LAST" -> KeyStrategy.LAST;
                case "NONE" -> KeyStrategy.NONE;
                default -> KeyStrategy.LAST; // Default if unknown
            };
        } else if (strategyObj instanceof Enum) {
            try {
                return KeyStrategy.valueOf(((Enum<?>) strategyObj).name());
            } catch (IllegalArgumentException e) {
                return KeyStrategy.LAST; // Default if unknown enum value
            }
        }

        return KeyStrategy.LAST; // Default
    }

    private JsonNumber parseNumber() {
        try {
            BigDecimal bd = parser.getBigDecimal();
            String numberStr = bd.toString();

            // Check if this is actually an integral number
            // A number is integral if it has no decimal point and no exponent,
            // OR if it's in scientific notation but represents a whole number
            boolean hasDecimalPoint = numberStr.contains(".");
            boolean hasExponent = numberStr.contains("E") || numberStr.contains("e");

            if (!hasDecimalPoint && !hasExponent) {
                // Plain integer like "123" - safe to convert to BigInteger
                try {
                    return JsonNumberBigInteger.valueOf(bd.toBigIntegerExact());
                } catch (ArithmeticException e) {
                    // Shouldn't happen for plain integers, but keep as BigDecimal just in case
                    return JsonNumberBigDecimal.of(bd);
                }
            } else if (hasExponent) {
                // Number in scientific notation like "1.7E308"
                // These should be kept as BigDecimal to preserve the exact representation
                return JsonNumberBigDecimal.of(bd);
            } else {
                // Number with decimal point like "123.45"
                // Check if it's actually integral (e.g., "123.000")
                if (bd.stripTrailingZeros().scale() <= 0) {
                    try {
                        return JsonNumberBigInteger.valueOf(bd.toBigIntegerExact());
                    } catch (ArithmeticException e) {
                        return JsonNumberBigDecimal.of(bd);
                    }
                } else {
                    // Has fractional part - keep as BigDecimal
                    return JsonNumberBigDecimal.of(bd);
                }
            }
        } catch (Exception e) {
            BigDecimal value = parser.getBigDecimal();
            return JsonNumberBigDecimal.of(value);
        }
    }

    @Override
    public void close() {
        parser.close();
    }

    private static class SimpleLocation implements JsonLocation {
        @Override
        public long getLineNumber() {
            return -1; // Line number not available
        }

        @Override
        public long getColumnNumber() {
            return -1; // Column number not available
        }

        @Override
        public long getStreamOffset() {
            return -1; // Stream offset not available
        }
    }
}
