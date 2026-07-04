/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Test to verify that JsonPatchImplBuilder uses JsonPatch.Operation enum correctly
 */
class JsonPatchImplBuilderEnumTest {

    @Test
    void testCreateOperationUsesEnum() {
        JsonPatchBuilder builder = Json.createPatchBuilder();
        
        // Test add operation
        JsonPatch patch = builder.add("/name", "John").build();
        JsonArray operations = patch.toJsonArray();
        
        assertEquals(1, operations.size());
        JsonObject operation = operations.getJsonObject(0);
        
        assertEquals("add", operation.getString("op"));
        assertEquals("/name", operation.getString("path"));
        assertEquals("John", operation.getString("value"));
    }

    @Test
    void testRemoveOperationUsesEnum() {
        JsonPatchBuilder builder = Json.createPatchBuilder();
        
        // Test remove operation
        JsonPatch patch = builder.remove("/name").build();
        JsonArray operations = patch.toJsonArray();
        
        assertEquals(1, operations.size());
        JsonObject operation = operations.getJsonObject(0);
        
        assertEquals("remove", operation.getString("op"));
        assertEquals("/name", operation.getString("path"));
        assertFalse(operation.containsKey("value"));
    }

    @Test
    void testReplaceOperationUsesEnum() {
        JsonPatchBuilder builder = Json.createPatchBuilder();
        
        // Test replace operation
        JsonPatch patch = builder.replace("/name", "Jane").build();
        JsonArray operations = patch.toJsonArray();
        
        assertEquals(1, operations.size());
        JsonObject operation = operations.getJsonObject(0);
        
        assertEquals("replace", operation.getString("op"));
        assertEquals("/name", operation.getString("path"));
        assertEquals("Jane", operation.getString("value"));
    }

    @Test
    void testTestOperationUsesEnum() {
        JsonPatchBuilder builder = Json.createPatchBuilder();
        
        // Test test operation
        JsonPatch patch = builder.test("/name", "John").build();
        JsonArray operations = patch.toJsonArray();
        
        assertEquals(1, operations.size());
        JsonObject operation = operations.getJsonObject(0);
        
        assertEquals("test", operation.getString("op"));
        assertEquals("/name", operation.getString("path"));
        assertEquals("John", operation.getString("value"));
    }

    @Test
    void testMultipleOperationsUseEnum() {
        JsonPatchBuilder builder = Json.createPatchBuilder();
        
        // Test multiple operations
        JsonPatch patch = builder
            .add("/name", "John")
            .replace("/age", 30)
            .remove("/oldField")
            .test("/status", "active")
            .build();
        
        JsonArray operations = patch.toJsonArray();
        assertEquals(4, operations.size());
        
        // Verify each operation uses the correct enum value
        assertEquals("add", operations.getJsonObject(0).getString("op"));
        assertEquals("replace", operations.getJsonObject(1).getString("op"));
        assertEquals("remove", operations.getJsonObject(2).getString("op"));
        assertEquals("test", operations.getJsonObject(3).getString("op"));
    }

    @Test
    void testMoveAndCopyOperationsUseEnum() {
        JsonPatchBuilder builder = Json.createPatchBuilder();
        
        // Test move and copy operations
        JsonPatch patch = builder
            .move("/newPath", "/oldPath")
            .copy("/copyPath", "/sourcePath")
            .build();
        
        JsonArray operations = patch.toJsonArray();
        assertEquals(2, operations.size());
        
        // Verify move operation
        JsonObject moveOp = operations.getJsonObject(0);
        assertEquals("move", moveOp.getString("op"));
        assertEquals("/newPath", moveOp.getString("path"));
        assertEquals("/oldPath", moveOp.getString("from"));
        
        // Verify copy operation
        JsonObject copyOp = operations.getJsonObject(1);
        assertEquals("copy", copyOp.getString("op"));
        assertEquals("/copyPath", copyOp.getString("path"));
        assertEquals("/sourcePath", copyOp.getString("from"));
    }
}