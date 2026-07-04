/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonNumber;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;

/**
 * Utility class for accessing and converting JSON values.
 *
 * @author Mikko Maunu
 */
final class ValueAccessor {

    private ValueAccessor() {
    }

    static int toInt(JsonValue value) {
        if (value instanceof JsonNumber jnum) {
            return jnum.intValue();
        }
        throw new ClassCastException("Value is not a JsonNumber");
    }

    static int toInt(JsonValue value, int defaultValue) {
        return value instanceof JsonNumber jnum ? jnum.intValue() : defaultValue;
    }

    static boolean toBoolean(JsonValue value) {
        if (value == JsonValue.TRUE) return true;
        if (value == JsonValue.FALSE) return false;
        throw new ClassCastException("Value is not a boolean");
    }

    static boolean toBoolean(JsonValue value, boolean defaultValue) {
        if (value == JsonValue.TRUE) return true;
        if (value == JsonValue.FALSE) return false;
        return defaultValue;
    }

    static String toString(JsonValue value) {
        if (value instanceof JsonString jstr) {
            return jstr.getString();
        }
        throw new ClassCastException("Value is not a JsonString");
    }

    static String toString(JsonValue value, String defaultValue) {
        return value instanceof JsonString jstr ? jstr.getString() : defaultValue;
    }
}
