/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.stream.JsonGenerator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.StringWriter;
import java.util.Map;

/**
 * Unit tests for JsonGeneratorImpl pretty printing functionality.
 */
class JsonGeneratorImplTest {

    @Test
    void testCompactOutputWithoutPrettyPrinting() {
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(null);
        StringWriter writer = new StringWriter();
        JsonGenerator gen = factory.createGenerator(writer);

        gen.writeStartObject().writeKey("name").write("John").writeKey("age").write(30).writeEnd();

        gen.close();
        String result = writer.toString();

        // Should be compact without any whitespace
        assertEquals("{\"name\":\"John\",\"age\":30}", result);
    }

    @Test
    void testPrettyPrintingEnabled() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", true);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);
        StringWriter writer = new StringWriter();
        JsonGenerator gen = factory.createGenerator(writer);

        gen.writeStartObject().writeKey("name").write("John").writeKey("age").write(30).writeEnd();

        gen.close();
        String result = writer.toString();

        // Should have newlines and indentation
        assertTrue(result.contains("\n"), "Should contain newlines");
        assertTrue(result.contains("  "), "Should contain indentation");
        assertTrue(result.contains("\"name\": \"John\""), "Should have space after colon");
    }

    @Test
    void testNestedObjectsPrettyPrinting() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", true);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);
        StringWriter writer = new StringWriter();
        JsonGenerator gen = factory.createGenerator(writer);

        gen.writeStartObject().writeKey("outer").writeStartObject().writeKey("inner").write("value").writeEnd()
                .writeEnd();

        gen.close();
        String result = writer.toString();

        // Should have increasing indentation for nested objects
        String[] lines = result.split("\n");
        assertTrue(lines.length > 1, "Should have multiple lines");

        // Find the line with "inner" and check it has more indentation
        boolean foundInnerWithIndentation = false;
        for (String line : lines) {
            if (line.contains("\"inner\"")) {
                // Should have 4 spaces (2 levels * 2 spaces each)
                assertTrue(line.startsWith("    "), "Inner object should have 4 spaces indentation");
                foundInnerWithIndentation = true;
                break;
            }
        }
        assertTrue(foundInnerWithIndentation, "Should find inner object with proper indentation");
    }

    @Test
    void testArrayPrettyPrinting() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", true);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);
        StringWriter writer = new StringWriter();
        JsonGenerator gen = factory.createGenerator(writer);

        gen.writeStartArray().write("item1").write("item2").write("item3").writeEnd();

        gen.close();
        String result = writer.toString();

        // Array elements should be on separate lines
        assertTrue(result.contains("\n"), "Should contain newlines");
        assertTrue(result.contains("  \"item1\""), "First item should be indented");
        assertTrue(result.contains("  \"item2\""), "Second item should be indented");
        assertTrue(result.contains("  \"item3\""), "Third item should be indented");
    }

    @Test
    void testMixedStructuresPrettyPrinting() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", true);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);
        StringWriter writer = new StringWriter();
        JsonGenerator gen = factory.createGenerator(writer);

        gen.writeStartObject().writeKey("name").write("Test").writeKey("numbers").writeStartArray().write(1).write(2)
                .write(3).writeEnd().writeKey("nested").writeStartObject().writeKey("field").write("value").writeEnd()
                .writeEnd();

        gen.close();
        String result = writer.toString();

        // Should have proper formatting for mixed structures
        assertTrue(result.contains("\n"), "Should contain newlines");
        assertTrue(result.contains("  \"name\": \"Test\""), "Should have proper key formatting");
        assertTrue(result.contains("  \"numbers\": ["), "Should have proper array start");
        assertTrue(result.contains("    1"), "Array elements should be indented");
        assertTrue(result.contains("  \"nested\": {"), "Should have proper object start");
    }

    @Test
    void testConfigInUseIncludesPrettyPrinting() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", true);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);

        Map<String, ?> configInUse = factory.getConfigInUse();

        assertTrue(configInUse.containsKey("jakarta.json.stream.JsonGenerator.prettyPrinting"));
        assertEquals(true, configInUse.get("jakarta.json.stream.JsonGenerator.prettyPrinting"));
    }

    @Test
    void testConfigInUseExcludesPrettyPrintingWhenNotSet() {
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(null);

        Map<String, ?> configInUse = factory.getConfigInUse();

        assertFalse(configInUse.containsKey("jakarta.json.stream.JsonGenerator.prettyPrinting"));
    }

    @Test
    void testConfigInUseReturnsReadOnlyMap() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", true);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);

        Map<String, ?> configInUse = factory.getConfigInUse();

        // Verify the map contains the expected configuration
        assertTrue(configInUse.containsKey("jakarta.json.stream.JsonGenerator.prettyPrinting"));
        assertEquals(true, configInUse.get("jakarta.json.stream.JsonGenerator.prettyPrinting"));

        // Verify the map is read-only by attempting to modify it
        assertThrows(UnsupportedOperationException.class, () -> {
            ((Map<String, Object>) configInUse).put("test", Boolean.TRUE);
        });
    }

    @Test
    void testReaderFactoryConfigInUseReturnsReadOnlyMap() {
        // Test JsonReaderFactory
        org.maunu.kaamos.jsonp.JsonReaderImplFactory factory = new org.maunu.kaamos.jsonp.JsonReaderImplFactory(
                Map.of("jakarta.json.JsonConfig.KEY_STRATEGY", "CASE_INSENSITIVE"));

        Map<String, ?> configInUse = factory.getConfigInUse();

        // Verify the map is empty (KEY_STRATEGY is not supported by default constructor)
        assertTrue(configInUse.isEmpty());

        // Verify the map is read-only by attempting to modify it
        assertThrows(UnsupportedOperationException.class, () -> {
            ((Map<String, Object>) configInUse).put("test", "value");
        });
    }

    @Test
    void testWriterFactoryConfigInUseReturnsReadOnlyMap() {
        // Test JsonWriterFactory
        org.maunu.kaamos.jsonp.JsonWriterImplFactory factory = new org.maunu.kaamos.jsonp.JsonWriterImplFactory(Map.of());

        Map<String, ?> configInUse = factory.getConfigInUse();
        assertTrue(configInUse.isEmpty(), "Config in use should be empty for JsonWriterFactory");

        // Verify the map is read-only by attempting to modify it
        assertThrows(UnsupportedOperationException.class, () -> {
            ((Map<String, Object>) configInUse).put("test", Boolean.TRUE);
        });
    }

    @Test
    void testParserFactoryConfigInUseReturnsReadOnlyMap() {
        // Test JsonParserFactory
        org.maunu.kaamos.jsonp.JsonParserImplFactory factory = new org.maunu.kaamos.jsonp.JsonParserImplFactory();

        Map<String, ?> configInUse = factory.getConfigInUse();

        // Verify the map is empty (no supported config)
        assertTrue(configInUse.isEmpty());

        // Verify the map is read-only by attempting to modify it
        assertThrows(UnsupportedOperationException.class, () -> {
            ((Map<String, Object>) configInUse).put("test", "value");
        });
    }

    @Test
    void testBuilderFactoryConfigInUseReturnsReadOnlyMap() {
        // Test JsonBuilderFactory
        org.maunu.kaamos.jsonp.JsonBuilderFactoryImpl factory = new org.maunu.kaamos.jsonp.JsonBuilderFactoryImpl();

        Map<String, ?> configInUse = factory.getConfigInUse();

        // Verify the map is empty (no supported config)
        assertTrue(configInUse.isEmpty());

        // Verify the map is read-only by attempting to modify it
        assertThrows(UnsupportedOperationException.class, () -> {
            ((Map<String, Object>) configInUse).put("test", "value");
        });
    }

    @Test
    void testJsonProviderCreatesDefensiveConfigCopies() {
        // Test that JsonProvider creates defensive copies of config maps
        JsonProviderImpl provider = new JsonProviderImpl();

        // Create a mutable config map
        Map<String, Object> originalConfig = new java.util.HashMap<>();
        originalConfig.put("jakarta.json.stream.JsonGenerator.prettyPrinting", true);

        // Create factory using the config
        jakarta.json.stream.JsonGeneratorFactory factory = provider.createGeneratorFactory(originalConfig);

        // Get the config in use from the factory
        Map<String, ?> configInUse = factory.getConfigInUse();

        // Verify the config is correctly copied
        assertTrue(configInUse.containsKey("jakarta.json.stream.JsonGenerator.prettyPrinting"));
        assertEquals(true, configInUse.get("jakarta.json.stream.JsonGenerator.prettyPrinting"));

        // Modify the original config - this should not affect the factory's config
        originalConfig.put("jakarta.json.stream.JsonGenerator.prettyPrinting", false);
        originalConfig.put("newProperty", "newValue");

        // Verify the factory's config is unchanged (defensive copy worked)
        assertTrue(configInUse.containsKey("jakarta.json.stream.JsonGenerator.prettyPrinting"));
        assertEquals(true, configInUse.get("jakarta.json.stream.JsonGenerator.prettyPrinting"));
        assertFalse(configInUse.containsKey("newProperty"));

        // Verify the factory's config is read-only
        assertThrows(UnsupportedOperationException.class, () -> {
            ((Map<String, Object>) configInUse).put("test", "value");
        });
    }

    @Test
    void testPrettyPrintingFalseExplicitly() {
        Map<String, Object> config = Map.of("jakarta.json.stream.JsonGenerator.prettyPrinting", false);
        JsonGeneratorImplFactory factory = new JsonGeneratorImplFactory(config);
        StringWriter writer = new StringWriter();
        JsonGenerator gen = factory.createGenerator(writer);

        gen.writeStartObject().writeKey("test").write("value").writeEnd();

        gen.close();
        String result = writer.toString();

        // Should be compact when pretty printing is explicitly false
        assertEquals("{\"test\":\"value\"}", result);
    }
}
