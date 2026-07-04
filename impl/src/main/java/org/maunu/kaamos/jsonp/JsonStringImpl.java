/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonString;

import java.util.Objects;

/**
 * Hex character lookup table for Unicode escaping.
 */
final class JsonStringifier {
    private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

    static String escape(String value) {
        // Worst case: every char requires unicode escape (6 chars) + 2 for quotes
        int capacity = value.length() * 6 + 2;
        StringBuilder sb = new StringBuilder(capacity);
        sb.append('"');

        char[] chars = value.toCharArray();
        for (char c : chars) {
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '/'  -> sb.append("\\/");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < ' ' || needsUnicodeEscape(c)) {
                        sb.append('\\').append('u')
                          .append(HEX_CHARS[(c >> 12) & 0xF])
                          .append(HEX_CHARS[(c >> 8) & 0xF])
                          .append(HEX_CHARS[(c >> 4) & 0xF])
                          .append(HEX_CHARS[c & 0xF]);
                    } else {
                        sb.append(c);
                    }
                }
            }
        }

        return sb.append('"').toString();
    }

    /**
     * Check if a character needs Unicode escaping per JSON spec.
     * Characters in ranges: U+0000-U+001F (control chars), 
     * U+0080-U+009F (C1 controls), U+2000-U+20FF (general punctuation)
     */
    private static boolean needsUnicodeEscape(char c) {
        return (c >= '\u0080' && c < '\u00a0') || (c >= '\u2000' && c < '\u2100');
    }

    private JsonStringifier() {
        // Utility class
    }
}

/**
 * Implementation of JsonString interface.
 *
 * @author Mikko Maunu
 */
public class JsonStringImpl implements JsonString {
    private final String value;

    private JsonStringImpl(String value) {
        this.value = Objects.requireNonNull(value, "String value cannot be null");
    }

    public static JsonString of(String value) {
        return value.isEmpty() ? EmptyJsonString.INSTANCE : new JsonStringImpl(value);
    }

    @Override
    public String getString() {
        return value;
    }

    @Override
    public CharSequence getChars() {
        return value;
    }

    @Override
    public ValueType getValueType() {
        return ValueType.STRING;
    }

    @Override
    public String toString() {
        return JsonStringifier.escape(value);
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof JsonString that && value.equals(that.getString());
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    private static class EmptyJsonString implements JsonString {
        public static final EmptyJsonString INSTANCE = new EmptyJsonString();

        private EmptyJsonString() {
        }

        @Override
        public String getString() {
            return "";
        }

        @Override
        public CharSequence getChars() {
            return "";
        }

        @Override
        public ValueType getValueType() {
            return ValueType.STRING;
        }

        @Override
        public String toString() {
            return "\"\"";
        }

        @Override
        public boolean equals(Object obj) {
            return this == obj || obj instanceof JsonString that && that.getString().isEmpty();
        }

        @Override
        public int hashCode() {
            return 0;
        }
    }
}
