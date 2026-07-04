/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;
import jakarta.json.stream.JsonGenerationException;
import jakarta.json.stream.JsonGenerator;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

/**
 * Implementation of JsonGenerator for streaming JSON generation.
 *
 * @author Mikko Maunu
 */
class JsonGeneratorImpl implements JsonGenerator {
    private static final String INDENT = "  ";
    private final Writer writer;
    private final Deque<Context> contextStack = new ArrayDeque<>();
    private final boolean prettyPrinting;
    private boolean needsComma;
    private boolean closed;
    private boolean rootStructureCompleted;
    private int indentationLevel;

    public JsonGeneratorImpl(Writer writer) {
        this(writer, false);
    }

    public JsonGeneratorImpl(Writer writer, boolean prettyPrinting) {
        this.writer = writer;
        this.prettyPrinting = prettyPrinting;
        contextStack.push(Context.ROOT);
    }

    public JsonGeneratorImpl(OutputStream out) {
        this(out, false);
    }

    public JsonGeneratorImpl(OutputStream out, boolean prettyPrinting) {
        this(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8), prettyPrinting);
    }

    public JsonGeneratorImpl(OutputStream out, Charset charset, boolean prettyPrinting) {
        this(new java.io.OutputStreamWriter(out, charset), prettyPrinting);
    }

    private static String escapeChar(char c) {
        return switch (c) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            case '\b' -> "\\b";
            case '\f' -> "\\f";
            case '\n' -> "\\n";
            case '\r' -> "\\r";
            case '\t' -> "\\t";
            default -> c < ' ' || (c >= '\u0080' && c < '\u00a0') || (c >= '\u2000' && c < '\u2100')
                    ? String.format("\\u%04x", (int) c) : String.valueOf(c);
        };
    }

    private void checkClosed() {
        if (closed) throw new IllegalStateException("Generator is closed");
    }

    private void checkContext(Context... expectedContexts) {
        checkClosed();
        Context current = contextStack.peek();

        // After completing a root structure, only allow new structures
        if (rootStructureCompleted && current == Context.ROOT && contextStack.size() == 1
                && !isStructureStartCall()) {
            throw new JsonGenerationException("Cannot write values at root level after completing a structure");
        }

        for (Context expected : expectedContexts) {
            if (current == expected) return;
        }
        throw new JsonGenerationException("Invalid context for operation: " + current);
    }

    private boolean isStructureStartCall() {
        for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
            String m = e.getMethodName();
            if (m.equals("writeStartObject") || m.equals("writeStartArray")) return true;
            if (m.equals("checkContext")) continue;
            break;
        }
        return false;
    }

    private void writeCommaIfNeeded() throws IOException {
        if (needsComma) {
            writer.write(',');
            if (prettyPrinting) writeNewlineAndIndent();
            needsComma = false;
        }
    }

    private void writeNewlineAndIndent() throws IOException {
        if (prettyPrinting) {
            writer.write('\n');
            writer.write(INDENT.repeat(indentationLevel));
        }
    }

    private void writeSpace() throws IOException {
        if (prettyPrinting) writer.write(' ');
    }

    private void prologue() throws IOException {
        checkClosed();
        checkContext(Context.ROOT, Context.ARRAY, Context.KEY);
        if (contextStack.peek() == Context.KEY) contextStack.pop();
        writeCommaIfNeeded();
    }

    private void epilogue() {
        needsComma = true;
    }

    private void writeStringInternal(String str) throws IOException {
        writer.write('"');
        for (int i = 0; i < str.length(); i++) {
            writer.write(escapeChar(str.charAt(i)));
        }
        writer.write('"');
    }

    private void writeJsonValueInternal(JsonValue value) throws IOException {
        if (value == JsonValue.TRUE) writer.write("true");
        else if (value == JsonValue.FALSE) writer.write("false");
        else if (value == JsonValue.NULL) writer.write("null");
        else if (value instanceof JsonString jstr) writeStringInternal(jstr.getString());
        else if (value instanceof JsonNumber) writer.write(value.toString());
        else if (value instanceof JsonObject jobj) writeJsonObjectInternal(jobj);
        else if (value instanceof JsonArray jarr) writeJsonArrayInternal(jarr);
    }

    private void writeJsonObjectInternal(JsonObject obj) throws IOException {
        writer.write('{');
        boolean first = true;
        for (Map.Entry<String, JsonValue> entry : obj.entrySet()) {
            if (!first) writer.write(",");
            if (prettyPrinting) writeNewlineAndIndent();
            writeStringInternal(entry.getKey());
            writer.write(":");
            if (prettyPrinting) writeSpace();
            writeJsonValueInternal(entry.getValue());
            first = false;
        }
        if (prettyPrinting && !obj.isEmpty()) {
            indentationLevel--;
            writeNewlineAndIndent();
            indentationLevel++;
        }
        writer.write('}');
    }

    private void writeJsonArrayInternal(JsonArray array) throws IOException {
        writer.write('[');
        boolean first = true;
        for (JsonValue element : array) {
            if (!first) writer.write(",");
            if (prettyPrinting) writeNewlineAndIndent();
            writeJsonValueInternal(element);
            first = false;
        }
        if (prettyPrinting && !array.isEmpty()) {
            indentationLevel--;
            writeNewlineAndIndent();
            indentationLevel++;
        }
        writer.write(']');
    }

    private JsonGenerator writeStart(String open, Context ctx, boolean indent) {
        try {
            checkClosed();
            checkContext(Context.ROOT, Context.ARRAY, Context.KEY);
            if (contextStack.peek() == Context.KEY) contextStack.pop();
            writeCommaIfNeeded();
            writer.write(open);
            contextStack.push(ctx);
            needsComma = false;
            if (prettyPrinting && indent) {
                indentationLevel++;
                writeNewlineAndIndent();
            }
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing JSON structure", e);
        }
    }

    @Override
    public JsonGenerator writeStartObject() {
        return writeStart("{", Context.OBJECT, true);
    }

    @Override
    public JsonGenerator writeKey(String name) {
        try {
            checkClosed();
            checkContext(Context.OBJECT);
            writeCommaIfNeeded();
            if (prettyPrinting) writeNewlineAndIndent();
            writeStringInternal(name);
            writer.write(':');
            writeSpace();
            contextStack.push(Context.KEY);
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing JSON key", e);
        }
    }

    @Override
    public JsonGenerator writeStartObject(String name) {
        return writeKey(name).writeStartObject();
    }

    @Override
    public JsonGenerator writeStartArray() {
        return writeStart("[", Context.ARRAY, true);
    }

    @Override
    public JsonGenerator writeStartArray(String name) {
        return writeKey(name).writeStartArray();
    }

    @Override
    public JsonGenerator writeNull(String name) {
        return writeKey(name).writeNull();
    }

    @Override
    public JsonGenerator writeEnd() {
        try {
            checkClosed();
            if (contextStack.size() <= 1)
                throw new JsonGenerationException("No open structure to close");

            Context current = contextStack.pop();
            if (prettyPrinting) {
                indentationLevel--;
                writeNewlineAndIndent();
            }

            if (current == Context.OBJECT) writer.write('}');
            else if (current == Context.ARRAY) writer.write(']');
            else if (current == Context.KEY)
                throw new JsonGenerationException("Cannot close structure in KEY context");

            if (contextStack.peek() == Context.ROOT && contextStack.size() == 1)
                rootStructureCompleted = true;
            else if (!contextStack.isEmpty() && contextStack.peek() != Context.ROOT)
                needsComma = true;

            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error closing JSON structure", e);
        }
    }

    @Override
    public JsonGenerator writeNull() {
        try {
            prologue();
            writer.write("null");
            epilogue();
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing null value", e);
        }
    }

    @Override
    public JsonGenerator write(String name, String value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(String value) {
        try {
            prologue();
            if (value == null) writer.write("null");
            else writeStringInternal(value);
            epilogue();
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing string value", e);
        }
    }

    @Override
    public JsonGenerator write(String name, BigInteger value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(String name, BigDecimal value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(String name, int value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(String name, long value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(String name, double value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(String name, boolean value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(BigDecimal value) {
        return writePrimitive(value);
    }

    @Override
    public JsonGenerator write(BigInteger value) {
        return writePrimitive(value);
    }

    @Override
    public JsonGenerator write(int value) {
        return writePrimitive(value);
    }

    @Override
    public JsonGenerator write(long value) {
        return writePrimitive(value);
    }

    @Override
    public JsonGenerator write(double value) {
        try {
            prologue();
            if (Double.isNaN(value) || Double.isInfinite(value))
                throw new NumberFormatException("JSON does not allow NaN or Infinite values");
            writer.write(Double.toString(value));
            epilogue();
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing double value", e);
        }
    }

    @Override
    public JsonGenerator write(boolean value) {
        try {
            prologue();
            writer.write(Boolean.toString(value));
            epilogue();
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing boolean value", e);
        }
    }

    @Override
    public JsonGenerator write(String name, JsonValue value) {
        return writeKey(name).write(value);
    }

    @Override
    public JsonGenerator write(JsonValue value) {
        try {
            prologue();
            writeJsonValueInternal(value);
            epilogue();
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing JsonValue", e);
        }
    }

    private JsonGenerator writePrimitive(Number value) {
        try {
            prologue();
            writer.write(value != null ? value.toString() : "null");
            epilogue();
            return this;
        } catch (IOException e) {
            throw new RuntimeException("Error writing value", e);
        }
    }

    @Override
    public void flush() {
        try {
            checkClosed();
            writer.flush();
        } catch (IOException e) {
            throw new JsonException("Error flushing generator", e);
        }
    }

    @Override
    public void close() {
        try {
            if (!closed) {
                if (contextStack.size() > 1)
                    throw new JsonGenerationException("JSON structures not properly closed before closing generator");
                writer.close();
                closed = true;
            }
        } catch (IOException e) {
            throw new JsonException("Error closing generator", e);
        }
    }

    private enum Context {
        ROOT, OBJECT, ARRAY, KEY
    }
}
