/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.util.*;

/**
 * Implementation of JsonObject interface.
 *
 * @author Mikko Maunu
 */
class JsonObjectImpl implements JsonObject, Map<String, JsonValue> {
    private static final String JSON_OBJECT_IS_IMMUTABLE_EXCEPTION_MSG = "JsonObject is immutable";
    private final LinkedHashMap<String, JsonValue> fields;

    JsonObjectImpl(LinkedHashMap<String, JsonValue> fields) {
        this.fields = fields;
    }

    public static JsonObjectImpl of(LinkedHashMap<String, JsonValue> fields) {
        return new JsonObjectImpl(fields);
    }

    private static UnsupportedOperationException immutable() {
        return new UnsupportedOperationException(JSON_OBJECT_IS_IMMUTABLE_EXCEPTION_MSG);
    }

    @Override
    public JsonValue get(Object key) {
        Objects.requireNonNull(key, "Key cannot be null");
        return fields.get(key);
    }

    private JsonValue getValueOrThrow(String name) {
        Objects.requireNonNull(name, "Name cannot be null");
        JsonValue value = fields.get(name);
        if (value == null) {
            throw new NullPointerException("Name " + name + " not found in JsonObject");
        }
        return value;
    }

    private JsonValue getValueOrNull(String name) {
        Objects.requireNonNull(name, "Name cannot be null");
        JsonValue value = fields.get(name);
        if (value == null || value == JsonValue.NULL) {
            return null;
        }
        return value;
    }

    @Override
    public boolean isNull(String name) {
        JsonValue value = getValueOrThrow(name);
        return value == JsonValue.NULL;
    }

    @Override
    public JsonString getJsonString(String name) {
        JsonValue value = getValueOrThrow(name);
        if (value == JsonValue.NULL) {
            return null;
        }
        if (value instanceof JsonString jstr) {
            return jstr;
        }
        throw new ClassCastException("Value for " + name + " is not a JsonString");
    }

    @Override
    public int getInt(String name) {
        JsonValue value = getValueOrThrow(name);
        fields.get(name);
        if (value == JsonValue.NULL) {
            throw new NullPointerException("Value for " + name + " is null");
        }
        return ValueAccessor.toInt(value);
    }

    @Override
    public int getInt(String name, int defaultValue) {
        JsonValue value = getValueOrNull(name);
        return value instanceof JsonNumber jnum ? jnum.intValue() : defaultValue;
    }

    @Override
    public boolean getBoolean(String name) {
        JsonValue value = getValueOrThrow(name);
        if (value == JsonValue.NULL) {
            throw new NullPointerException("Value for " + name + " is null");
        }
        return ValueAccessor.toBoolean(value);
    }

    @Override
    public boolean getBoolean(String name, boolean defaultValue) {
        JsonValue value = getValueOrNull(name);
        return ValueAccessor.toBoolean(value, defaultValue);
    }

    @Override
    public String getString(String name) {
        JsonValue value = getValueOrThrow(name);
        if (value == JsonValue.NULL) {
            throw new NullPointerException("Value for " + name + " is null");
        }
        return ValueAccessor.toString(value);
    }

    @Override
    public String getString(String name, String defaultValue) {
        JsonValue value = getValueOrNull(name);
        return ValueAccessor.toString(value, defaultValue);
    }

    @Override
    public JsonNumber getJsonNumber(String name) {
        JsonValue value = getValueOrThrow(name);
        if (value == JsonValue.NULL) {
            return null;
        }
        if (value instanceof JsonNumber jnum) {
            return jnum;
        }
        throw new ClassCastException("Value for " + name + " is not a JsonNumber");
    }

    @Override
    public JsonObject getJsonObject(String name) {
        JsonValue value = getValueOrThrow(name);
        if (value == JsonValue.NULL) {
            return null;
        }
        if (value instanceof JsonObject jobj) {
            return jobj;
        }
        throw new ClassCastException("Value for " + name + " is not a JsonObject");
    }

    @Override
    public JsonArray getJsonArray(String name) {
        JsonValue value = getValueOrThrow(name);
        if (value == JsonValue.NULL) {
            return null;
        }
        if (value instanceof JsonArray jarr) {
            return jarr;
        }
        throw new ClassCastException("Value for " + name + " is not a JsonArray");
    }

    @Override
    public boolean containsKey(Object key) {
        return key instanceof String str && fields.containsKey(str);
    }

    @Override
    public int size() {
        return fields.size();
    }

    @Override
    public boolean isEmpty() {
        return fields.isEmpty();
    }

    @Override
    public Set<String> keySet() {
        return Collections.unmodifiableSet(fields.keySet());
    }

    @Override
    public Set<Map.Entry<String, JsonValue>> entrySet() {
        return Collections.unmodifiableSet(fields.entrySet());
    }

    @Override
    public Collection<JsonValue> values() {
        return Collections.unmodifiableCollection(fields.values());
    }

    @Override
    public boolean containsValue(Object value) {
        return fields.containsValue(value);
    }

    @Override
    public JsonValue getOrDefault(Object key, JsonValue defaultValue) {
        return fields.getOrDefault(key, defaultValue);
    }

    @Override
    public void forEach(java.util.function.BiConsumer<? super String, ? super JsonValue> action) {
        fields.forEach(action);
    }

    @Override
    public void replaceAll(
            java.util.function.BiFunction<? super String, ? super JsonValue, ? extends JsonValue> function) {
        throw immutable();
    }

    @Override
    public JsonValue put(String key, JsonValue value) {
        throw immutable();
    }

    @Override
    public JsonValue remove(Object key) {
        throw immutable();
    }

    @Override
    public void putAll(Map<? extends String, ? extends JsonValue> m) {
        throw immutable();
    }

    @Override
    public void clear() {
        throw immutable();
    }

    @Override
    public ValueType getValueType() {
        return ValueType.OBJECT;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        // Maintain insertion order for consistent JSON output
        for (Map.Entry<String, JsonValue> entry : fields.entrySet()) {
            if (!first) {
                sb.append(",");
            }
            sb.append("\"").append(entry.getKey()).append("\":");
            JsonValue value = entry.getValue();
            if (value instanceof JsonString jstr) {
                sb.append(value);
            } else if (value == JsonValue.NULL) {
                sb.append("null");
            } else if (value == JsonValue.TRUE || value == JsonValue.FALSE) {
                sb.append(value);
            } else {
                sb.append(value.toString());
            }
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        switch (obj) {
            // If comparing with another JsonObjectImpl, compare fields directly
            case JsonObjectImpl heySonObject -> {
                return fields.equals(heySonObject.fields);
            }
            // If comparing with a Map, use Map.equals() for simplicity
            case Map<?, ?> otherMap -> {
                return fields.equals(otherMap);
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public int hashCode() {
        return fields.hashCode();
    }
}
