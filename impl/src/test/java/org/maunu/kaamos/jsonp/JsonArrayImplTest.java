/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonArray;
import jakarta.json.JsonValue;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

/**
 * Unit tests for JsonArrayImpl equals method.
 */
class JsonArrayImplTest {

    @Test
    void testEqualsWithSameInstance() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        assertTrue(array.equals(array));
    }

    @Test
    void testEqualsWithNull() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        assertFalse(array.equals(null));
    }

    @Test
    void testEqualsWithDifferentJsonArrayImpl() {
        JsonArray array1 = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        JsonArray array2 = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        assertTrue(array1.equals(array2));
    }

    @Test
    void testEqualsWithDifferentJsonArrayImplContent() {
        JsonArray array1 = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        JsonArray array2 = JsonArrayImpl.of(List.of(JsonValue.FALSE, JsonValue.TRUE));
        assertFalse(array1.equals(array2));
    }

    @Test
    void testEqualsWithList() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        List<JsonValue> list = Arrays.asList(JsonValue.TRUE, JsonValue.FALSE);
        assertTrue(array.equals(list));
    }

    @Test
    void testEqualsWithDifferentList() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        List<JsonValue> list = Arrays.asList(JsonValue.FALSE, JsonValue.TRUE);
        assertFalse(array.equals(list));
    }

    @Test
    void testEqualsWithDifferentType() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        String notAnArray = "not an array";
        assertFalse(array.equals(notAnArray));
    }

    @Test
    void testEqualsWithEmptyArrays() {
        JsonArray array1 = JsonArrayImpl.of(List.of());
        JsonArray array2 = JsonArrayImpl.of(List.of());
        assertTrue(array1.equals(array2));
    }

    @Test
    void testEqualsWithEmptyList() {
        JsonArray array = JsonArrayImpl.of(List.of());
        List<JsonValue> list = List.of();
        assertTrue(array.equals(list));
    }

    @Test
    void testEqualsWithNestedArrays() {
        JsonArray innerArray1 = JsonArrayImpl.of(List.of(JsonValue.TRUE));
        JsonArray innerArray2 = JsonArrayImpl.of(List.of(JsonValue.TRUE));
        JsonArray outerArray1 = JsonArrayImpl.of(List.of(innerArray1));
        JsonArray outerArray2 = JsonArrayImpl.of(List.of(innerArray2));
        assertTrue(outerArray1.equals(outerArray2));
    }

    @Test
    void testEqualsWithDifferentNestedArrays() {
        JsonArray innerArray1 = JsonArrayImpl.of(List.of(JsonValue.TRUE));
        JsonArray innerArray2 = JsonArrayImpl.of(List.of(JsonValue.FALSE));
        JsonArray outerArray1 = JsonArrayImpl.of(List.of(innerArray1));
        JsonArray outerArray2 = JsonArrayImpl.of(List.of(innerArray2));
        assertFalse(outerArray1.equals(outerArray2));
    }

    @Test
    void testEqualsWithNullInList() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.NULL));
        List<JsonValue> list = Arrays.asList(JsonValue.TRUE, JsonValue.NULL);
        assertTrue(array.equals(list));
    }

    @Test
    void testEqualsWithDifferentSize() {
        JsonArray array1 = JsonArrayImpl.of(List.of(JsonValue.TRUE));
        JsonArray array2 = JsonArrayImpl.of(List.of(JsonValue.TRUE, JsonValue.FALSE));
        assertFalse(array1.equals(array2));
    }

    @Test
    void testEqualsWithDifferentSizeList() {
        JsonArray array = JsonArrayImpl.of(List.of(JsonValue.TRUE));
        List<JsonValue> list = Arrays.asList(JsonValue.TRUE, JsonValue.FALSE);
        assertFalse(array.equals(list));
    }
}
