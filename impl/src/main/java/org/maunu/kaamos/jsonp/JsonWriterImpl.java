/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Implementation of JsonWriter for writing JSON to output streams.
 *
 * @author Mikko Maunu
 */
class JsonWriterImpl implements JsonWriter {
    private final Writer writer;
    private final boolean prettyPrinting;
    private boolean closed = false;
    private boolean writeCalled = false;

    public JsonWriterImpl(Writer writer) {
        this(writer, false);
    }

    public JsonWriterImpl(Writer writer, boolean prettyPrinting) {
        this.writer = writer;
        this.prettyPrinting = prettyPrinting;
    }

    public JsonWriterImpl(OutputStream out) {
        this(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8), false);
    }

    public JsonWriterImpl(OutputStream out, boolean prettyPrinting) {
        this(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8), prettyPrinting);
    }

    public JsonWriterImpl(OutputStream out, Charset charset, boolean prettyPrinting) {
        this(new java.io.OutputStreamWriter(out, charset), prettyPrinting);
    }

    @Override
    public void writeObject(JsonObject object) {
        checkState();
        try {
            if (prettyPrinting) {
                writePrettyPrint(object.toString());
            } else {
                writer.write(object.toString());
            }
            writeCalled = true;
        } catch (IOException e) {
            throw new JsonException("Error writing JSON object", e);
        }
    }

    @Override
    public void writeArray(JsonArray array) {
        checkState();
        try {
            if (prettyPrinting) {
                writePrettyPrint(array.toString());
            } else {
                writer.write(array.toString());
            }
            writeCalled = true;
        } catch (IOException e) {
            throw new JsonException("Error writing JSON array", e);
        }
    }

    @Override
    public void write(JsonStructure value) {
        checkState();
        if (value instanceof JsonObject jobj) {
            writeObject(jobj);
        } else if (value instanceof JsonArray jarr) {
            writeArray(jarr);
        }
        writeCalled = true;
    }

    @Override
    public void write(JsonValue value) {
        checkState();
        try {
            writeJsonValue(value);
            writeCalled = true;
        } catch (IOException e) {
            throw new JsonException("Error writing JSON value", e);
        }
    }

    private void writeJsonValue(JsonValue value) throws IOException {
        if (value == JsonValue.TRUE) {
            writer.write("true");
        } else if (value == JsonValue.FALSE) {
            writer.write("false");
        } else if (value == JsonValue.NULL) {
            writer.write("null");
        } else if (value instanceof JsonString jstr) {
            writeString(jstr.getString());
        } else if (value instanceof JsonNumber jnum) {
            writer.write(jnum.toString());
        } else if (value instanceof JsonObject jobj) {
            writeObject(jobj);
        } else if (value instanceof JsonArray jarr) {
            writeArray(jarr);
        }
    }

    /**
     * Write a properly escaped JSON string
     */
    private void writeString(String str) throws IOException {
        writer.write('"');
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            switch (c) {
                case '"':
                    writer.write("\"");
                    break;
                case '\\':
                    writer.write("\\\\");
                    break;
                case '/':
                    writer.write("\\/");
                    break;
                case '\b':
                    writer.write("\\b");
                    break;
                case '\f':
                    writer.write("\\f");
                    break;
                case '\n':
                    writer.write("\\n");
                    break;
                case '\r':
                    writer.write("\\r");
                    break;
                case '\t':
                    writer.write("\\t");
                    break;
                default:
                    // Check if character needs Unicode escaping
                    if (c < ' ' || (c >= '\u0080' && c < '\u00a0') || (c >= '\u2000' && c < '\u2100')) {
                        writer.write(String.format("\\u%04x", (int) c));
                    } else {
                        writer.write(c);
                    }
            }
        }
        writer.write('"');
    }

    /**
     * Simple pretty printing - just add indentation and newlines
     */
    private void writePrettyPrint(String json) throws IOException {
        // Simple pretty printing implementation
        // This is a basic implementation that adds indentation and newlines
        int indent = 0;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            switch (c) {
                case '{':
                case '[':
                    writer.write(c);
                    writer.write('\n');
                    indent++;
                    writeIndent(indent);
                    break;
                case '}':
                case ']':
                    writer.write('\n');
                    indent--;
                    writeIndent(indent);
                    writer.write(c);
                    break;
                case ',':
                    writer.write(c);
                    writer.write('\n');
                    writeIndent(indent);
                    break;
                case ':':
                    writer.write(c);
                    writer.write(' ');
                    break;
                default:
                    writer.write(c);
            }
        }
    }

    private void writeIndent(int indent) throws IOException {
        for (int i = 0; i < indent; i++) {
            writer.write("  ");
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        try {
            writer.close();
            closed = true;
        } catch (IOException e) {
            throw new JsonException("Error closing writer", e);
        }
    }

    private void checkState() {
        if (closed) {
            throw new IllegalStateException("Writer is closed");
        }
        if (writeCalled) {
            throw new IllegalStateException("write method already called");
        }
    }
}