/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.util.*;
import java.util.stream.Stream;

/**
 * Immutable implementation of {@link JsonArray} interface.
 *
 * <p>This class provides a concrete implementation of the JSON-P array model.
 * JsonArray instances are immutable and thread-safe.
 *
 * @author Mikko Maunu
 */
class JsonArrayImpl implements JsonArray {
    private final List<JsonValue> elements;

    /**
     * Constructs a JsonArrayImpl with the specified elements.
     *
     * @param elements the list of JsonValue elements (must not be null)
     * @throws NullPointerException if elements is null
     */
    JsonArrayImpl(List<JsonValue> elements) {
        this.elements = List.copyOf(Objects.requireNonNull(elements, "elements cannot be null"));
    }

    /**
     * Creates a JsonArray from a list of JsonValue elements.
     *
     * @param elements the list of JsonValue elements to include in the array
     * @return a JsonArray containing the specified elements, or
     * {@link JsonValue#EMPTY_JSON_ARRAY} if the list is empty
     */
    public static JsonArray of(List<JsonValue> elements) {
        return elements.isEmpty() ? JsonValue.EMPTY_JSON_ARRAY : new JsonArrayImpl(elements);
    }

    private static UnsupportedOperationException immutableException() {
        return new UnsupportedOperationException("JsonArray is immutable");
    }

    @Override
    public JsonValue get(int index) {
        return elements.get(index);
    }

    @Override
    public int indexOf(Object o) {
        return elements.indexOf(o);
    }

    @Override
    public int lastIndexOf(Object o) {
        return elements.lastIndexOf(o);
    }

    @Override
    public JsonObject getJsonObject(int index) {
        return (JsonObject) elements.get(index);
    }

    @Override
    public JsonArray getJsonArray(int index) {
        return (JsonArray) elements.get(index);
    }

    @Override
    public boolean isNull(int index) {
        return elements.get(index) == JsonValue.NULL;
    }

    @Override
    public JsonString getJsonString(int index) {
        return (JsonString) elements.get(index);
    }

    @Override
    public JsonNumber getJsonNumber(int index) {
        return (JsonNumber) elements.get(index);
    }

    @Override
    public <T extends JsonValue> List<T> getValuesAs(Class<T> clazz) {
        return (List<T>) elements;
    }

    @Override
    public int getInt(int index) {
        if (index < 0 || index >= elements.size()) {
            throw new IndexOutOfBoundsException(index);
        }
        return ValueAccessor.toInt(elements.get(index));
    }

    @Override
    public int getInt(int index, int defaultValue) {
        if (index < 0 || index >= elements.size()) {
            return defaultValue;
        }
        return ValueAccessor.toInt(elements.get(index), defaultValue);
    }

    @Override
    public boolean getBoolean(int index) {
        var value = elements.get(index);
        if (value == JsonValue.TRUE) return true;
        if (value == JsonValue.FALSE) return false;
        throw new ClassCastException("Value is not a boolean");
    }

    @Override
    public boolean getBoolean(int index, boolean defaultValue) {
        if (index < 0 || index >= elements.size()) {
            return defaultValue;
        }
        return ValueAccessor.toBoolean(elements.get(index), defaultValue);
    }

    @Override
    public String getString(int index) {
        return ValueAccessor.toString(elements.get(index));
    }

    @Override
    public String getString(int index, String defaultValue) {
        if (index < 0 || index >= elements.size()) {
            return defaultValue;
        }
        return ValueAccessor.toString(elements.get(index), defaultValue);
    }

    @Override
    public int size() {
        return elements.size();
    }

    @Override
    public boolean isEmpty() {
        return elements.isEmpty();
    }

    @Override
    public boolean contains(Object o) {
        return elements.contains(o);
    }

    @Override
    public Iterator<JsonValue> iterator() {
        return elements.iterator();
    }

    @Override
    public Object[] toArray() {
        return elements.toArray();
    }

    @Override
    public <T> T[] toArray(T[] a) {
        return elements.toArray(a);
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return new HashSet<>(elements).containsAll(c);
    }

    @Override
    public Stream<JsonValue> stream() {
        return elements.stream();
    }

    @Override
    public Stream<JsonValue> parallelStream() {
        return elements.parallelStream();
    }

    @Override
    public ValueType getValueType() {
        return ValueType.ARRAY;
    }

    @Override
    public String toString() {
        if (elements.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder(elements.size() * 9 + 2);
        sb.append("[");
        
        // Add first element without leading comma
        sb.append(elements.get(0).toString());
        
        // Add remaining elements with leading comma
        for (int i = 1; i < elements.size(); i++) {
            sb.append(",");
            sb.append(elements.get(i).toString());
        }
        
        sb.append("]");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;

        if (obj instanceof JsonArrayImpl other) {
            return elements.equals(other.elements);
        }

        if (obj instanceof List<?> otherList) {
            return elements.equals(otherList);
        }

        return false;
    }

    @Override
    public int hashCode() {
        return elements.hashCode();
    }

    @Override
    public JsonValue set(int index, JsonValue element) {
        throw immutableException();
    }

    @Override
    public void add(int index, JsonValue element) {
        throw immutableException();
    }

    @Override
    public JsonValue remove(int index) {
        throw immutableException();
    }

    @Override
    public ListIterator<JsonValue> listIterator() {
        throw immutableException();
    }

    @Override
    public ListIterator<JsonValue> listIterator(int index) {
        throw immutableException();
    }

    @Override
    public List<JsonValue> subList(int fromIndex, int toIndex) {
        throw immutableException();
    }

    @Override
    public boolean add(JsonValue jsonValue) {
        throw immutableException();
    }

    @Override
    public boolean remove(Object o) {
        throw immutableException();
    }

    @Override
    public boolean addAll(Collection<? extends JsonValue> c) {
        throw immutableException();
    }

    @Override
    public boolean addAll(int index, Collection<? extends JsonValue> c) {
        throw immutableException();
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        throw immutableException();
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        throw immutableException();
    }

    @Override
    public void clear() {
        throw immutableException();
    }
}
