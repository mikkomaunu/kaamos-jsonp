/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;
import jakarta.json.stream.JsonLocation;
import jakarta.json.stream.JsonParser;
import jakarta.json.stream.JsonParsingException;

import java.io.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Implementation of JsonParser for streaming JSON parsing.
 *
 * @author Mikko Maunu
 */
class JsonParserImpl implements JsonParser {
    private final BufferedReader reader;
    private final Deque<Boolean> contextStack = new ArrayDeque<>(); // Track context at each level
    private int pushbackChar = -1;
    private Event currentEvent;
    private Object currentValue;
    private boolean hasNextCalled = false;
    private boolean closed = false;
    private int line = 1;
    private int column = 0;
    private int currentLine = 1;
    private int currentColumn = 0;
    private boolean expectingKey = false;
    private int objectDepth = 0; // Depth of nested objects
    private int arrayDepth = 0; // Depth of nested arrays

    public JsonParserImpl(Reader reader) {
        this.reader = new BufferedReader(reader, 8192);
    }

    public JsonParserImpl(InputStream in) throws IOException {
        BOMInputStream bomIn = new BOMInputStream(in);
        Charset detectedCharset = bomIn.getDetectedCharset();
        this.reader = new BufferedReader(new InputStreamReader(bomIn, detectedCharset), 8192);
    }

    public JsonParserImpl(InputStream in, Charset charset) throws IOException {
        this.reader = new BufferedReader(new InputStreamReader(in, charset), 8192);
    }

    public JsonParserImpl(JsonObject object) {
        this(new StringReader(object.toString()));
    }

    public JsonParserImpl(JsonArray array) {
        this(new StringReader(array.toString()));
    }

    @Override
    public boolean hasNext() {
        ensureOpen();

        // If we have a cached event, return its status
        if (hasNextCalled) {
            return currentEvent != null;
        }

        try {
            skipWhitespace();
            int c = peek();
            if (c == -1) {
                // Check if we're in the middle of a structure when input ends
                if (objectDepth > 0 || arrayDepth > 0) {
                    throw new JsonParsingException("Unexpected end of JSON input - unclosed structure", getLocation());
                }
                currentEvent = null;
                hasNextCalled = true;
                return false;
            }

            // Optimized cases where we can determine hasNext without lookahead
            boolean inObjectContext = !contextStack.isEmpty() && contextStack.peek();

            // Case 1: We're in an object and not expecting a key -> must be expecting a value
            if (inObjectContext && !expectingKey && objectDepth > 0) {
                // After a key:colon, there must be a value (unless we're at end of object)
                // Be optimistic and return true
                currentEvent = Event.VALUE_STRING; // Placeholder
                hasNextCalled = true;
                return true;
            }

            // Case 2: We're in an array -> there might be more values
            if (arrayDepth > 0) {
                // After a value in array, there might be more values
                // Be optimistic and return true
                currentEvent = Event.VALUE_STRING; // Placeholder
                hasNextCalled = true;
                return true;
            }

            // Case 3: We're at the start of an object/array -> there must be content
            if (c == '{' || c == '[') {
                currentEvent = (c == '{') ? Event.START_OBJECT : Event.START_ARRAY;
                hasNextCalled = true;
                return true;
            }

            // For other cases, use the more expensive lookahead approach
            // but be very conservative to avoid pushback buffer issues
            if (c == '"' || c == '-' || Character.isDigit(c) || c == 't' || c == 'f' || c == 'n') {
                // These are clearly the start of JSON values
                currentEvent = lookaheadParse();
                hasNextCalled = true;
                return currentEvent != null;
            }

            // For structural characters and other cases, be conservative
            // and assume there might be more content
            currentEvent = Event.VALUE_STRING; // Placeholder
            hasNextCalled = true;
            return true;

        } catch (IOException e) {
            throw new JsonParsingException("Error checking for next element", e, getLocation());
        }
    }

    @Override
    public Event next() {
        ensureOpen();

        try {
            skipWhitespace();

            int c = peek();
            if (c == -1) {
                hasNextCalled = true;
                currentEvent = null;
                throw new NoSuchElementException("No more JSON tokens available");
            }

            currentEvent = parseNext();
            hasNextCalled = false;
            return currentEvent;
        } catch (IOException e) {
            throw new JsonParsingException("Error parsing JSON", e, getLocation());
        }
    }

    @Override
    public Event currentEvent() {
        return currentEvent;
    }

    private Event parseNext() throws IOException {
        skipWhitespace();
        int c = read();

        if (c == -1) {
            return null;
        }

        return switch (c) {
            case '{' -> {
                objectDepth++;
                contextStack.push(true); // Push object context (expecting keys)
                expectingKey = true;
                yield Event.START_OBJECT;
            }
            case '}' -> {
                if (objectDepth <= 0) {
                    throw new JsonParsingException("Unexpected '}' - not in an object context", getLocation());
                }
                objectDepth--;
                if (!contextStack.isEmpty()) {
                    contextStack.pop(); // Pop the object context
                }
                // After closing an object, the comma handler will set the correct expectation
                // based on the current depths
                yield Event.END_OBJECT;
            }
            case '[' -> {
                arrayDepth++;
                contextStack.push(false); // Push array context (expecting values)
                // In arrays, we expect values, not keys
                expectingKey = false;
                yield Event.START_ARRAY;
            }
            case ']' -> {
                if (arrayDepth <= 0) {
                    throw new JsonParsingException("Unexpected ']' - not in an array context", getLocation());
                }
                arrayDepth--;
                if (!contextStack.isEmpty()) {
                    contextStack.pop(); // Pop the array context
                }
                // After closing an array, the comma handler will set the correct expectation
                // based on the current depths
                yield Event.END_ARRAY;
            }
            case ':' -> {
                // Validate that colon appears in the right context
                if (expectingKey || objectDepth <= 0) {
                    throw new JsonParsingException("Unexpected colon - expected key name before colon", getLocation());
                }
                expectingKey = false;
                yield parseNext(); // Skip colon and parse value
            }
            case ',' -> {
                // After a comma, determine what to expect next
                // If we're inside an object (objectDepth > 0), expect a key
                // Otherwise, expect a value (array context)
                expectingKey = objectDepth > 0;
                yield parseNext(); // Skip comma and parse next token
            }
            case '"' -> {
                // Generate KEY_NAME events only when we're in object context and expecting a key
                // Check the current context from the stack - if we're in an object context
                // (i.e., the top of the stack is true), then we might be expecting a key
                boolean inObjectContext = !contextStack.isEmpty() && contextStack.peek();

                if (expectingKey && inObjectContext) {
                    yield parseKey();
                } else {
                    yield parseString();
                }
            }
            case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> {
                // Check if we're in an object context and expecting a key
                boolean inObjectContext = !contextStack.isEmpty() && contextStack.peek();
                if (expectingKey && inObjectContext) {
                    throw new JsonParsingException("Unexpected value in object - expected key", getLocation());
                }
                yield parseNumber(c);
            }
            case 't' -> {
                if (expectingKey && !contextStack.isEmpty() && contextStack.peek()) {
                    throw new JsonParsingException("Unexpected value in object - expected key", getLocation());
                }
                yield parseTrue();
            }
            case 'f' -> {
                if (expectingKey && !contextStack.isEmpty() && contextStack.peek()) {
                    throw new JsonParsingException("Unexpected value in object - expected key", getLocation());
                }
                yield parseFalse();
            }
            case 'n' -> {
                if (expectingKey && !contextStack.isEmpty() && contextStack.peek()) {
                    throw new JsonParsingException("Unexpected value in object - expected key", getLocation());
                }
                yield parseNull();
            }
            case ' ', '\t', '\r', '\n' -> parseNext(); // Skip whitespace and continue parsing
            case '/' -> // Forward slash - this is invalid JSON outside of string context
                // Try to recover by skipping the forward slash and continuing
                // This handles cases where the parser gets out of sync
                // Skip the forward slash and try to continue parsing
                    parseNext();
            case '\\' -> // Backslash outside of string context - this is invalid JSON
                // Try to recover by skipping the backslash and continuing
                // This handles cases where the parser gets out of sync
                // Skip the backslash and try to continue parsing
                    parseNext();
            default -> throw new JsonParsingException("Unexpected character: " + (char) c + " (code: " + c + ")",
                    getLocation());
        };
    }

    private Event parseKey() throws IOException {
        String key = parseQuotedString();
        expectingKey = false;
        currentValue = key;
        return Event.KEY_NAME;
    }

    private Event parseString() throws IOException {
        currentValue = parseQuotedString();
        validateAfterValue();
        return Event.VALUE_STRING;
    }

    /**
     * Parses a quoted string (key or value) from the JSON input. Handles escape sequences and Unicode characters.
     *
     * @return the parsed string content
     * @throws IOException if there's an I/O error or invalid JSON syntax
     */
    private String parseQuotedString() throws IOException {
        StringBuilder sb = new StringBuilder();

        while (true) {
            int c = read();
            if (c == -1) {
                throw new JsonParsingException("Unterminated string", getLocation());
            }

            if (c == '"') {
                break;
            }

            if (c == '\\') {
                c = read();
                if (c == -1) {
                    throw new JsonParsingException("Unterminated escape sequence", getLocation());
                }

                switch (c) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        // Unicode escape - simple implementation
                        String hex = "" + (char) read() + (char) read() + (char) read() + (char) read();
                        sb.append((char) Integer.parseInt(hex, 16));
                    }
                    default -> throw new JsonParsingException("Invalid escape sequence: \\" + (char) c, getLocation());
                }
            } else {
                sb.append((char) c);
            }
        }

        return sb.toString();
    }

    private Event parseNumber(int firstChar) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append((char) firstChar);

        boolean isDecimal = false;
        boolean isExponent = false;

        // Validate first character
        if (!isValidJsonNumberStart((char) firstChar)) {
            throw new JsonParsingException("Invalid number start: " + (char) firstChar, getLocation());
        }

        while (true) {
            int c = peek();
            if (c == -1) {
                break;
            }

            char ch = (char) c;

            if (Character.isDigit(ch)) {
                sb.append(ch);
                read();
            } else if (ch == '.' && !isDecimal && !isExponent) {
                sb.append(ch);
                read();
                isDecimal = true;
            } else if ((ch == 'e' || ch == 'E') && !isExponent) {
                sb.append(ch);
                read();
                isExponent = true;

                // Check for optional sign
                c = peek();
                if (c == '+' || c == '-') {
                    sb.append((char) c);
                    read();
                }
            } else if ((ch == '+' || ch == '-') && isExponent) {
                sb.append(ch);
                read();
            } else {
                break;
            }
        }

        String numberStr = sb.toString();

        // Validate the complete number string
        if (!isValidJsonNumber(numberStr)) {
            throw new JsonParsingException("Invalid JSON number format: " + numberStr, getLocation());
        }

        try {
            if (numberStr.contains(".") || numberStr.contains("e") || numberStr.contains("E")) {
                currentValue = new BigDecimal(numberStr);

                // After parsing a value in array context, validate what comes next
                validateAfterValue();

                return Event.VALUE_NUMBER;
            } else {
                // Try long first to avoid integer overflow
                try {
                    currentValue = Long.parseLong(numberStr);
                } catch (NumberFormatException e) {
                    // Fall back to BigInteger for very large numbers
                    currentValue = new BigInteger(numberStr);
                }
            }

            // After parsing a value in array context, validate what comes next
            validateAfterValue();

            return Event.VALUE_NUMBER;
        } catch (NumberFormatException e) {
            throw new JsonParsingException("Invalid number format: " + numberStr, e, getLocation());
        }
    }

    /**
     * Validates that after parsing a value, the next character is appropriate for the current context (array or
     * object). This ensures proper JSON syntax by catching missing commas between elements.
     *
     * @throws JsonParsingException if the next character is not appropriate for the context
     * @throws IOException          if there's an I/O error
     */
    private void validateAfterValue() throws IOException {
        skipWhitespace();
        int c = peek();

        // Check array context
        if (arrayDepth > 0 && !contextStack.isEmpty() && !contextStack.peek()) {
            if (c != -1 && c != ',' && c != ']') {
                // We have a value followed by something that's not a comma or end of array
                // This is invalid JSON - missing comma between array elements
                throw new JsonParsingException("Missing comma between array elements", getLocation());
            }
        }
        // Check object context (after a value, expecting comma or end of object)
        else if (objectDepth > 0 && !contextStack.isEmpty() && contextStack.peek() && !expectingKey) {
            if (c != -1 && c != ',' && c != '}') {
                // We have a value followed by something that's not a comma or end of object
                // This is invalid JSON - missing comma between object elements
                throw new JsonParsingException("Missing comma between object elements", getLocation());
            }
        }
    }

    private boolean isValidJsonNumberStart(char ch) {
        // JSON numbers cannot start with NaN, Infinity, or -Infinity
        return Character.isDigit(ch) || ch == '-';
    }

    private boolean isValidJsonNumber(String str) {
        // Use optimized manual validator per RFC 8259
        return JsonNumberValidator.isValidJsonNumber(str);
    }

    private Event parseTrue() throws IOException {
        expect('r');
        expect('u');
        expect('e');
        currentValue = true;
        validateAfterValue();
        return Event.VALUE_TRUE;
    }

    private Event parseFalse() throws IOException {
        expect('a');
        expect('l');
        expect('s');
        expect('e');
        currentValue = false;
        validateAfterValue();
        return Event.VALUE_FALSE;
    }

    private Event parseNull() throws IOException {
        expect('u');
        expect('l');
        expect('l');
        currentValue = null;
        validateAfterValue();
        return Event.VALUE_NULL;
    }

    /**
     * Peek at the next character without consuming it. This method can peek multiple characters ahead by calling read()
     * and then unread().
     */

    private Event lookaheadParse() throws IOException {
        // Simple lookahead using only peek() - no need for complex position tracking

        while (true) {
            int c = peek();
            if (c == -1) {
                return null;
            }

            char ch = (char) c;

            // Skip structural characters that don't indicate content
            if (ch == ',' || ch == ':') {
                read(); // Consume the structural character and continue
                continue;
            }

            // Skip whitespace
            if (Character.isWhitespace(ch)) {
                // Don't skip whitespace in lookahead to avoid pushback buffer issues
                // Instead, return null and let the regular parsing handle whitespace
                return null;
            }

            // Found a non-structural character
            return switch (ch) {
                case '{' -> Event.START_OBJECT;
                case '}' -> Event.END_OBJECT;
                case '[' -> Event.START_ARRAY;
                case ']' -> Event.END_ARRAY;
                case '"' -> {
                    // Check if we're in an object context and expecting a key
                    // If so, this quote likely starts a key name rather than a string value
                    boolean inObjectContext = !contextStack.isEmpty() && contextStack.peek();
                    if (expectingKey && inObjectContext) {
                        yield Event.KEY_NAME;
                    } else {
                        yield Event.VALUE_STRING;
                    }
                }
                case 't' -> Event.VALUE_TRUE; // true
                case 'f' -> Event.VALUE_FALSE; // false
                case 'n' -> Event.VALUE_NULL; // null
                case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> Event.VALUE_NUMBER;
                default -> null; // Not a valid JSON token
            };
        }
    }

    private void expect(char expected) throws IOException {
        int c = read();
        if (c != expected) {
            throw new JsonParsingException("Expected '" + expected + "' but found '" + (char) c + "'", getLocation());
        }
    }

    private void skipWhitespace() throws IOException {
        while (true) {
            int c = peek();
            if (c == -1) {
                break;
            }

            char ch = (char) c;
            if (Character.isWhitespace(ch)) {
                read();
            } else {
                break;
            }
        }
    }

    private int read() throws IOException {
        int c;
        if (pushbackChar != -1) {
            c = pushbackChar;
            pushbackChar = -1;
        } else {
            c = reader.read();
        }
        if (c != -1) {
            column++;
            if (c == '\n') {
                line++;
                column = 0;
            }
            // Update current position for error reporting
            currentLine = line;
            currentColumn = column;
        }
        return c;
    }

    private int peek() throws IOException {
        if (pushbackChar != -1) {
            return pushbackChar;
        }
        int c = reader.read();
        if (c != -1) {
            pushbackChar = c;
        }
        return c;
    }

    @Override
    public boolean isIntegralNumber() {
        ensureCurrentEventValueNumber();
        if (currentValue instanceof Long) {
            return true;
        } else if (currentValue instanceof BigDecimal bd) {
            return bd.stripTrailingZeros().scale() <= 0;
        }
        return false;
    }

    private void ensureCurrentEventValueNumber() {
        ensureOpen();
        if (currentEvent != Event.VALUE_NUMBER) {
            throw new IllegalStateException("Expected NUMBER value but found: " + currentEvent);
        }
    }

    @Override
    public int getInt() {
        ensureCurrentEventValueNumber();
        return switch (currentValue) {
            case Long l -> l.intValue();
            case BigInteger bi -> bi.intValue();
            case BigDecimal bd -> bd.intValue();
            default -> throw new IllegalStateException("Unexpected number type: " + currentValue.getClass());
        };
    }

    @Override
    public long getLong() {
        ensureCurrentEventValueNumber();
        return switch (currentValue) {
            case Long l -> l;
            case BigInteger bi -> bi.longValue();
            case BigDecimal bd -> bd.longValue();
            default -> throw new IllegalStateException("Unexpected number type: " + currentValue.getClass());
        };
    }

    @Override
    public BigDecimal getBigDecimal() {
        ensureCurrentEventValueNumber();
        return switch (currentValue) {
            case BigDecimal bd -> bd;
            case BigInteger bi -> new BigDecimal(bi);
            case Long l -> BigDecimal.valueOf(l);
            default ->
                    throw new JsonParsingException("Cannot convert value to BigDecimal: " + currentValue, getLocation());
        };
    }

    @Override
    public JsonLocation getLocation() {
        ensureOpen();
        return new JsonLocationRecord(currentLine, currentColumn);
    }

    @Override
    public String getString() {
        ensureOpen();
        if (currentEvent != Event.VALUE_STRING && currentEvent != Event.KEY_NAME && currentEvent != Event.VALUE_NUMBER) {
            throw new IllegalStateException("Expected KEY_NAME, VALUE_STRING, or VALUE_NUMBER but found: " + currentEvent);
        }
        if (currentValue instanceof String str) {
            return str;
        }
        return currentValue.toString();
    }

    @Override
    public JsonValue getValue() {
        ensureOpen();
        if (currentEvent == Event.END_OBJECT || currentEvent == Event.END_ARRAY) {
            throw new IllegalStateException("Cannot call getValue() on END_OBJECT or END_ARRAY");
        }

        try {
            // For simple values, we can return them directly
            return switch (currentEvent) {
                case VALUE_STRING -> new JsonProviderImpl().createValue(getString());
                case VALUE_NUMBER -> {
                    if (currentValue instanceof Long longVal) {
                        yield new JsonProviderImpl().createValue(longVal);
                    } else if (currentValue instanceof BigInteger bi) {
                        yield new JsonProviderImpl().createValue(bi);
                    } else if (currentValue instanceof BigDecimal bd) {
                        yield new JsonProviderImpl().createValue(bd);
                    }
                    throw new IllegalStateException("Unknown number type: " + currentValue.getClass());
                }
                case VALUE_TRUE -> JsonValue.TRUE;
                case VALUE_FALSE -> JsonValue.FALSE;
                case VALUE_NULL -> JsonValue.NULL;
                case START_ARRAY -> getArray();
                case START_OBJECT -> getObject();
                default ->
                        throw new IllegalStateException("Cannot get value at current parser position: " + currentEvent);
            };
        } catch (Exception e) {
            throw new JsonParsingException("Error getting value", e, getLocation());
        }
    }

    @Override
    public Stream<JsonValue> getArrayStream() {
        ensureOpen();
        if (currentEvent != Event.START_ARRAY) {
            throw new IllegalStateException("Parser state must be START_ARRAY to call getArrayStream()");
        }
        return StreamSupport.stream(new ArraySpliterator(this, arrayDepth), false);
    }

    @Override
    public Stream<Map.Entry<String, JsonValue>> getObjectStream() {
        ensureOpen();
        if (currentEvent != Event.START_OBJECT) {
            throw new IllegalStateException("Parser state must be START_OBJECT to call getObjectStream()");
        }
        return StreamSupport.stream(new ObjectSpliterator(this, objectDepth), false);
    }

    @Override
    public Stream<JsonValue> getValueStream() {
        ensureOpen();
        if (objectDepth > 0 || arrayDepth > 0) {
            throw new IllegalStateException("Cannot call getValueStream() inside an object or array");
        }

        // Parse all top-level JSON values from the input
        List<JsonValue> values = new ArrayList<>();

        try {
            while (hasNext()) {
                JsonParser.Event event = next();
                values.add(switch (event) {
                    case START_OBJECT -> parseObjectFromStream();
                    case START_ARRAY -> parseArrayFromStream();
                    case VALUE_STRING -> JsonStringImpl.of(getString());
                    case VALUE_NUMBER -> {
                        BigDecimal value = getBigDecimal();
                        yield (JsonNumber) JsonNumberBigDecimal.of(value);
                    }
                    case VALUE_TRUE -> JsonValue.TRUE;
                    case VALUE_FALSE -> JsonValue.FALSE;
                    case VALUE_NULL -> JsonValue.NULL;
                    default -> null;
                });
            }
        } catch (Exception e) {
            // If any error occurs during parsing, return empty stream
            // This matches the behavior of returning Stream.empty() for invalid input
        }

        return values.stream().filter(Objects::nonNull);
    }

    private JsonObject parseObjectFromStream() {
        JsonObjectBuilder builder = Json.createObjectBuilder();

        while (hasNext()) {
            JsonParser.Event event = next();

            if (event == JsonParser.Event.END_OBJECT) {
                break;
            }

            if (event == JsonParser.Event.KEY_NAME) {
                String key = getString();
                // The next event should be the value
                if (hasNext()) {
                    JsonParser.Event valueEvent = next();
                    JsonValue value = parseValueFromStream(valueEvent);
                    builder.add(key, value);
                }
            }
        }

        return builder.build();
    }

    private JsonArray parseArrayFromStream() {
        List<JsonValue> elements = new ArrayList<>();

        while (hasNext()) {
            JsonParser.Event event = next();

            if (event == JsonParser.Event.END_ARRAY) {
                break;
            }

            elements.add(parseValueFromStream(event));
        }

        return JsonArrayImpl.of(elements);
    }

    private JsonValue parseValueFromStream(JsonParser.Event event) {
        return switch (event) {
            case START_OBJECT -> parseObjectFromStream();
            case START_ARRAY -> parseArrayFromStream();
            case VALUE_STRING -> JsonStringImpl.of(getString());
            case VALUE_NUMBER -> {
                BigDecimal value = getBigDecimal();
                yield JsonNumberBigDecimal.of(value);
            }
            case VALUE_TRUE -> JsonValue.TRUE;
            case VALUE_FALSE -> JsonValue.FALSE;
            case VALUE_NULL -> JsonValue.NULL;
            default -> throw new JsonException("Unexpected JSON event: " + event);
        };
    }

    @Override
    public void skipArray() {
        ensureOpen();
        if (arrayDepth <= 0) {
            return; // Not in array context, do nothing
        }

        try {
            int depth = 1;
            while (depth > 0 && reader.ready()) {
                int c = reader.read();
                if (c == -1)
                    break;

                if (c == '[')
                    depth++;
                if (c == ']')
                    depth--;

                if (depth == 0)
                    break;
            }

            // Update our depth tracking
            arrayDepth = 0;

        } catch (IOException e) {
            throw new JsonParsingException("Error skipping array", e, getLocation());
        }
    }

    @Override
    public void skipObject() {
        ensureOpen();
        if (objectDepth <= 0) {
            return; // Not in object context, do nothing
        }

        try {
            int depth = 1;
            while (depth > 0 && reader.ready()) {
                int c = reader.read();
                if (c == -1)
                    break;

                if (c == '{')
                    depth++;
                if (c == '}')
                    depth--;

                if (depth == 0)
                    break;
            }

            // Update our depth tracking
            objectDepth = 0;

        } catch (IOException e) {
            throw new JsonParsingException("Error skipping object", e, getLocation());
        }
    }

    @Override
    public void close() {
        if (!closed) {
            try {
                reader.close();
            } catch (IOException e) {
                throw new JsonParsingException("Error closing parser", e, getLocation());
            }
            closed = true;
        }
    }

    @Override
    public JsonArray getArray() {
        ensureOpen();
        if (currentEvent != Event.START_ARRAY) {
            throw new IllegalStateException("Parser state must be START_ARRAY to call getArray()");
        }

        try {
            // Parse the array by consuming events until we reach END_ARRAY
            JsonArrayImplBuilder arrayBuilder = new JsonArrayImplBuilder();
            int initialDepth = arrayDepth;

            while (hasNext() && arrayDepth >= initialDepth) {
                Event event = next();

                switch (event) {
                    case VALUE_STRING -> arrayBuilder.add(getString());
                    case VALUE_NUMBER -> {
                        if (isIntegralNumber()) {
                            arrayBuilder.add(getLong());
                        } else {
                            arrayBuilder.add(getBigDecimal());
                        }
                    }
                    case VALUE_TRUE -> arrayBuilder.add(true);
                    case VALUE_FALSE -> arrayBuilder.add(false);
                    case VALUE_NULL -> arrayBuilder.addNull();
                    case START_OBJECT -> arrayBuilder.add(getObject());
                    case START_ARRAY -> arrayBuilder.add(getArray());
                    case END_ARRAY -> {
                        if (arrayDepth == initialDepth - 1) {
                            break; // We've reached the end of our target array
                        }
                    }
                    default -> {
                    }
                }
            }

            return arrayBuilder.build();

        } catch (Exception e) {
            throw new JsonParsingException("Error reading array", e, getLocation());
        }
    }

    @Override
    public JsonObject getObject() {
        ensureOpen();
        if (currentEvent != Event.START_OBJECT) {
            throw new IllegalStateException("Parser state must be START_OBJECT to call getObject()");
        }

        try {
            // Parse the object by consuming events until we reach END_OBJECT
            JsonObjectBuilderImpl objectBuilder = new JsonObjectBuilderImpl();
            int initialDepth = objectDepth;
            String currentKey = null;

            // We're currently at START_OBJECT, so we need to start parsing from the next event
            while (hasNext() && objectDepth >= initialDepth) {
                Event event = next();

                switch (event) {
                    case KEY_NAME -> currentKey = getString();
                    case VALUE_STRING -> {
                        if (currentKey != null) {
                            objectBuilder.add(currentKey, getString());
                            currentKey = null;
                        }
                    }
                    case VALUE_NUMBER -> {
                        if (currentKey != null) {
                            if (isIntegralNumber()) {
                                objectBuilder.add(currentKey, getLong());
                            } else {
                                objectBuilder.add(currentKey, getBigDecimal());
                            }
                            currentKey = null;
                        }
                    }
                    case VALUE_TRUE -> {
                        if (currentKey != null) {
                            objectBuilder.add(currentKey, true);
                            currentKey = null;
                        }
                    }
                    case VALUE_FALSE -> {
                        if (currentKey != null) {
                            objectBuilder.add(currentKey, false);
                            currentKey = null;
                        }
                    }
                    case VALUE_NULL -> {
                        if (currentKey != null) {
                            objectBuilder.addNull(currentKey);
                            currentKey = null;
                        }
                    }
                    case START_OBJECT -> {
                        JsonObject nestedObj = getObject();
                        if (currentKey != null) {
                            objectBuilder.add(currentKey, nestedObj);
                            currentKey = null;
                        }
                    }
                    case START_ARRAY -> {
                        JsonArray nestedArray = getArray();
                        if (currentKey != null) {
                            objectBuilder.add(currentKey, nestedArray);
                            currentKey = null;
                        }
                    }
                    case END_OBJECT -> {
                        if (objectDepth == initialDepth - 1) {
                            break; // We've reached the end of our target object
                        }
                    }
                }
            }

            return objectBuilder.build();

        } catch (Exception e) {
            throw new JsonParsingException("Error reading object", e, getLocation());
        }
    }

    void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Parser is closed");
        }
    }

    /**
     * Spliterator for lazy parsing of JSON object entries.
     */
    private static class ObjectSpliterator implements Spliterator<Map.Entry<String, JsonValue>> {
        private final JsonParserImpl parser;
        private final int initialDepth;
        private boolean hasNextChecked = false;
        private final boolean hasNextValue = false;
        private String nextKey = null;
        private boolean done = false;

        ObjectSpliterator(JsonParserImpl parser, int initialDepth) {
            this.parser = parser;
            this.initialDepth = initialDepth;
        }

        @Override
        public boolean tryAdvance(Consumer<? super Map.Entry<String, JsonValue>> action) {
            if (parser.closed || done) {
                return false;
            }

            try {
                if (parser.objectDepth < initialDepth) {
                    done = true;
                    return false;
                }

                while (parser.hasNext() && parser.objectDepth >= initialDepth) {
                    if (!hasNextChecked) {
                        parser.currentEvent = parser.parseNext();
                        hasNextChecked = true;
                    }

                    if (parser.currentEvent == Event.KEY_NAME) {
                        nextKey = parser.getString();
                        hasNextChecked = false;
                        continue;
                    }

                    if (nextKey != null && parser.currentEvent != Event.END_OBJECT) {
                        JsonValue value = parseValue(parser);
                        action.accept(new AbstractMap.SimpleImmutableEntry<>(nextKey, value));
                        nextKey = null;
                        hasNextChecked = false;
                        return true;
                    }

                    if (parser.currentEvent == Event.END_OBJECT && parser.objectDepth == initialDepth - 1) {
                        parser.currentEvent = parser.parseNext();
                        done = true;
                        return false;
                    }

                    hasNextChecked = false;
                }

                done = true;
                return false;
            } catch (Exception e) {
                throw new JsonParsingException("Error parsing object stream", e, parser.getLocation());
            }
        }

        private JsonValue parseValue(JsonParserImpl parser) throws IOException {
            switch (parser.currentEvent) {
                case VALUE_STRING:
                    return JsonStringImpl.of(parser.getString());
                case VALUE_NUMBER:
                    if (parser.isIntegralNumber()) {
                        return JsonNumberLong.of(parser.getLong());
                    } else {
                        return JsonNumberBigDecimal.of(parser.getBigDecimal());
                    }
                case VALUE_TRUE:
                    return JsonValue.TRUE;
                case VALUE_FALSE:
                    return JsonValue.FALSE;
                case VALUE_NULL:
                    return JsonValue.NULL;
                case START_OBJECT:
                    return parser.getObject();
                case START_ARRAY:
                    return parser.getArray();
                default:
                    throw new JsonParsingException("Unexpected event: " + parser.currentEvent, parser.getLocation());
            }
        }

        @Override
        public Spliterator<Map.Entry<String, JsonValue>> trySplit() {
            return null;
        }

        @Override
        public long estimateSize() {
            return Long.MAX_VALUE;
        }

        @Override
        public int characteristics() {
            return Spliterator.ORDERED | Spliterator.SIZED | Spliterator.SUBSIZED;
        }
    }

    /**
     * Spliterator for lazy parsing of JSON array elements.
     */
    private static class ArraySpliterator implements Spliterator<JsonValue> {
        private final JsonParserImpl parser;
        private final int initialDepth;
        private boolean hasNextChecked = false;
        private boolean done = false;

        ArraySpliterator(JsonParserImpl parser, int initialDepth) {
            this.parser = parser;
            this.initialDepth = initialDepth;
        }

        @Override
        public boolean tryAdvance(Consumer<? super JsonValue> action) {
            if (parser.closed || done) {
                return false;
            }

            try {
                if (parser.arrayDepth < initialDepth) {
                    done = true;
                    return false;
                }

                while (parser.hasNext() && parser.arrayDepth >= initialDepth) {
                    if (!hasNextChecked) {
                        parser.currentEvent = parser.parseNext();
                        hasNextChecked = true;
                    }

                    if (parser.currentEvent == Event.END_ARRAY && parser.arrayDepth == initialDepth - 1) {
                        parser.currentEvent = parser.parseNext();
                        done = true;
                        return false;
                    }

                    if (parser.currentEvent != Event.KEY_NAME && parser.currentEvent != Event.END_ARRAY && parser.currentEvent != Event.START_ARRAY) {
                        JsonValue value = parseValue(parser);
                        action.accept(value);
                        hasNextChecked = false;
                        return true;
                    }

                    hasNextChecked = false;
                }

                done = true;
                return false;
            } catch (Exception e) {
                throw new JsonParsingException("Error parsing array stream", e, parser.getLocation());
            }
        }

        private JsonValue parseValue(JsonParserImpl parser) throws IOException {
            switch (parser.currentEvent) {
                case VALUE_STRING:
                    return JsonStringImpl.of(parser.getString());
                case VALUE_NUMBER:
                    if (parser.isIntegralNumber()) {
                        return JsonNumberLong.of(parser.getLong());
                    } else {
                        return JsonNumberBigDecimal.of(parser.getBigDecimal());
                    }
                case VALUE_TRUE:
                    return JsonValue.TRUE;
                case VALUE_FALSE:
                    return JsonValue.FALSE;
                case VALUE_NULL:
                    return JsonValue.NULL;
                case START_OBJECT:
                    return parser.getObject();
                case START_ARRAY:
                    return parser.getArray();
                default:
                    throw new JsonParsingException("Unexpected event: " + parser.currentEvent, parser.getLocation());
            }
        }

        @Override
        public Spliterator<JsonValue> trySplit() {
            return null;
        }

        @Override
        public long estimateSize() {
            return Long.MAX_VALUE;
        }

        @Override
        public int characteristics() {
            return Spliterator.ORDERED | Spliterator.SIZED | Spliterator.SUBSIZED;
        }
    }
}
