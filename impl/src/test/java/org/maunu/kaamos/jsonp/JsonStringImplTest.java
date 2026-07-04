/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonString;
import jakarta.json.JsonValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JsonStringImplTest {

    @Test
    void testOf() {
        assertNotNull(JsonStringImpl.of("hello"));
        assertEquals("hello", JsonStringImpl.of("hello").getString());

        JsonString empty1 = JsonStringImpl.of("");
        JsonString empty2 = JsonStringImpl.of("");
        assertSame(empty1, empty2, "Empty strings should return the same EMPTY singleton");
        
        assertThrows(NullPointerException.class, () -> JsonStringImpl.of(null));
    }

    @Test
    void testGetString() {
        assertEquals("test value", JsonStringImpl.of("test value").getString());
        assertEquals("", JsonStringImpl.of("").getString());
    }

    @Test
    void testGetChars() {
        assertEquals("test", JsonStringImpl.of("test").getChars().toString());
        assertEquals("", JsonStringImpl.of("").getChars().toString());
    }

    @Test
    void testGetValueType() {
        JsonString jsonString = JsonStringImpl.of("test");
        assertEquals(JsonValue.ValueType.STRING, jsonString.getValueType());
    }

    @Test
    void testToString() {
        assertEquals("\"hello\"", JsonStringImpl.of("hello").toString());
        assertEquals("\"\"", JsonStringImpl.of("").toString());
        assertEquals("\"he\\\"llo\"", JsonStringImpl.of("he\"llo").toString());
        assertEquals("\"he\\\\llo\"", JsonStringImpl.of("he\\llo").toString());
        assertEquals("\"he\\/llo\"", JsonStringImpl.of("he/llo").toString());
        assertEquals("\"he\\bllo\"", JsonStringImpl.of("he\bllo").toString());
        assertEquals("\"he\\fllo\"", JsonStringImpl.of("he\fllo").toString());
        assertEquals("\"he\\nllo\"", JsonStringImpl.of("he\nllo").toString());
        assertEquals("\"he\\rllo\"", JsonStringImpl.of("he\rllo").toString());
        assertEquals("\"he\\tllo\"", JsonStringImpl.of("he\tllo").toString());
        assertEquals("\"he\\u0001llo\"", JsonStringImpl.of("he\u0001llo").toString());
    }

    @Test
    void testEquals() {
        JsonString jsonString = JsonStringImpl.of("test");
        
        assertTrue(jsonString.equals(jsonString));
        assertTrue(jsonString.equals(JsonStringImpl.of("test")));
        assertFalse(jsonString.equals(JsonStringImpl.of("test2")));
        assertFalse(jsonString.equals(null));
        assertFalse(jsonString.equals("test"));
        assertTrue(jsonString.equals((JsonString) JsonStringImpl.of("test")));
    }

    @Test
    void testHashCode() {
        JsonString jsonString1 = JsonStringImpl.of("test");
        JsonString jsonString2 = JsonStringImpl.of("test");
        
        assertEquals(jsonString1.hashCode(), jsonString2.hashCode());
        assertNotEquals(jsonString1.hashCode(), JsonStringImpl.of("test2").hashCode());
        assertEquals(jsonString1.hashCode(), jsonString1.hashCode());
    }
}
