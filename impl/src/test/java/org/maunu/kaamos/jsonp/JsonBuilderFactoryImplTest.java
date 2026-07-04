/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;


import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonValue;
import org.junit.jupiter.api.Test;
import java.util.Collection;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonBuilderFactoryImplTest {

    @Test
    void testCreateObjectBuilderWithNullJsonObject() {
        JsonBuilderFactoryImpl factory = new JsonBuilderFactoryImpl();
        assertThrows(NullPointerException.class, () -> {
            factory.createObjectBuilder((JsonObject) null);
        });
    }

    @Test
    void testCreateObjectBuilderWithNullMap() {
        JsonBuilderFactoryImpl factory = new JsonBuilderFactoryImpl();
        assertThrows(NullPointerException.class, () -> {
            factory.createObjectBuilder((Map<String, Object>) null);
        });
    }

    @Test
    void testCreateArrayBuilderWithNullCollection() {
        JsonBuilderFactoryImpl factory = new JsonBuilderFactoryImpl();
        assertThrows(NullPointerException.class, () -> {
            factory.createArrayBuilder((Collection<?>) null);
        });
    }

    @Test
    void testCreateArrayBuilderWithNullJsonArray() {
        JsonBuilderFactoryImpl factory = new JsonBuilderFactoryImpl();
        assertThrows(NullPointerException.class, () -> {
            factory.createArrayBuilder((JsonArray) null);
        });
    }


    @Test
    void testCreateObjectBuilderWithMapContainingNullValue() {
        JsonBuilderFactoryImpl factory = new JsonBuilderFactoryImpl();
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("key1", "value1");
        map.put("key2", null);
        // Should not throw NullPointerException, null values should be handled
        assertDoesNotThrow(() -> {
            factory.createObjectBuilder(map);
        });
    }

    @Test
    void testCreateArrayBuilderWithCollectionContainingNull() {
        JsonBuilderFactoryImpl factory = new JsonBuilderFactoryImpl();
        Collection<Object> collection = new java.util.ArrayList<>();
        collection.add("value1");
        collection.add(null);
        collection.add("value2");
        // Should not throw NullPointerException, null values should be handled
        assertDoesNotThrow(() -> {
            factory.createArrayBuilder(collection);
        });
    }
}
