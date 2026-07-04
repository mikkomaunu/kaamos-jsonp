/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Basic implementation of JSON Patch (RFC 6902)
 *
 * @author Mikko Maunu
 */
class JsonPatchImpl implements JsonPatch {
    private final JsonArray operations;

    public JsonPatchImpl(JsonArray operations) {
        this.operations = operations;
    }

    @Override
    public <T extends JsonStructure> T apply(T target) {
        JsonStructure result = target;

        // Apply each operation in order
        for (int i = 0; i < operations.size(); i++) {
            JsonObject operation = operations.getJsonObject(i);
            result = applyOperation(result, operation);
        }

        return (T) result;
    }

    private JsonStructure applyOperation(JsonStructure target, JsonObject operation) {
        String op = operation.getString("op");
        JsonPatch.Operation operationType = JsonPatch.Operation.fromOperationName(op);
        String path = operation.getString("path");

        return switch (operationType) {
            case ADD -> applyAdd(target, path, operation.get("value"));
            case REMOVE -> applyRemove(target, path);
            case REPLACE -> applyReplace(target, path, operation.get("value"));
            case MOVE -> applyMove(target, path, operation.getString("from"));
            case COPY -> applyCopy(target, path, operation.getString("from"));
            case TEST -> {
                applyTest(target, path, operation.get("value"));
                yield target;
            }
        };
    }


    private JsonStructure applyAdd(JsonStructure target, String path, JsonValue value) {
        // Handle empty path or "/" - replace entire document
        if (path.isEmpty() || path.equals("/")) {
            if (value instanceof JsonStructure structure) {
                return structure;
            } else {
                // If value is not a structure, we need to wrap it appropriately
                // According to RFC 6902, the target should be replaced with the value
                throw new JsonException("Cannot replace document with non-structure value");
            }
        }

        if (target instanceof JsonObject jobj) {
            return applyAddToObject(jobj, path, value);
        } else if (target instanceof JsonArray jarr) {
            return applyAddToArray(jarr, path, value);
        }
        return target;
    }

    private JsonObject applyAddToObject(JsonObject target, String path, JsonValue value) {
        if (path.startsWith("/")) {
            String cleanPath = path.substring(1);

            if (cleanPath.contains("/")) {
                // Nested path - need to create intermediate objects
                return applyAddToNestedObject(target, cleanPath, value);
            } else {
                // Simple root level path
                JsonObjectBuilder builder = Json.createObjectBuilder();
                // Copy all existing fields
                for (String existingKey : target.keySet()) {
                    builder.add(existingKey, target.get(existingKey));
                }
                // Add the new field
                builder.add(cleanPath, value);
                return builder.build();
            }
        }
        return target;
    }

    private JsonObject applyAddToNestedObject(JsonObject target, String path, JsonValue value) {
        String[] pathParts = path.split("/", 2);
        String currentKey = pathParts[0];
        String remainingPath = pathParts.length > 1 ? pathParts[1] : "";

        JsonObjectBuilder builder = Json.createObjectBuilder();
        boolean keyHandled = false;

        // Copy all existing fields
        for (String existingKey : target.keySet()) {
            if (existingKey.equals(currentKey)) {
                keyHandled = true;
                // This key already exists - need to recurse into it
                JsonValue existingValue = target.get(existingKey);
                if (remainingPath.isEmpty()) {
                    // We've reached the final level - replace the existing value
                    builder.add(currentKey, value);
                } else if (existingValue instanceof JsonObject jobj) {
                    // Recursively apply the add operation to the nested object
                    JsonObject nestedResult = applyAddToNestedObject(jobj, remainingPath, value);
                    builder.add(currentKey, nestedResult);
                } else {
                    // The existing value is not an object - according to RFC 6902,
                    // we should replace it with an object containing the new structure
                    JsonObject newNestedObject = applyAddToObject(Json.createObjectBuilder().build(),
                            "/" + remainingPath, value);
                    builder.add(currentKey, newNestedObject);
                }
            } else {
                builder.add(existingKey, target.get(existingKey));
            }
        }

        // If the current key doesn't exist, we can't add to it
        if (!keyHandled) {
            // According to RFC 6902, add operation should fail if parent path doesn't exist
            throw new JsonException("Add operation failed: parent path " + "/" + currentKey + " does not exist");
        }

        // If we get here, the current key exists and we've handled it
        // The nested operation should have been performed recursively

        return builder.build();
    }

    private JsonArray applyAddToArray(JsonArray target, String path, JsonValue value) {
        // Simple implementation - only handle array indices
        if (path.startsWith("/")) {
            String indexStr = path.substring(1);
            try {
                int index = Integer.parseInt(indexStr);
                if (index >= 0 && index <= target.size()) {
                    List<JsonValue> elements = new ArrayList<>();
                    // Copy existing elements up to the index
                    for (int i = 0; i < index; i++) {
                        elements.add(target.get(i));
                    }
                    // Add the new element
                    elements.add(value);
                    // Copy remaining elements
                    for (int i = index; i < target.size(); i++) {
                        elements.add(target.get(i));
                    }
                    return JsonArrayImpl.of(elements);
                }
            } catch (NumberFormatException e) {
                // Not a valid array index
            }
        }
        return target;
    }

    private JsonStructure applyRemove(JsonStructure target, String path) {
        if (target instanceof JsonObject jobj) {
            return applyRemoveFromObject(jobj, path);
        } else if (target instanceof JsonArray jarr) {
            return applyRemoveFromArray(jarr, path);
        }
        return target;
    }

    private JsonObject applyRemoveFromObject(JsonObject target, String path) {
        if (path.startsWith("/")) {
            String cleanPath = path.substring(1);

            if (cleanPath.contains("/")) {
                // Nested path - need to recurse into nested objects
                return applyRemoveFromNestedObject(target, cleanPath);
            } else {
                // Simple root level path
                if (target.containsKey(cleanPath)) {
                    JsonObjectBuilder builder = Json.createObjectBuilder();
                    // Copy all existing fields except the one to remove
                    for (String existingKey : target.keySet()) {
                        if (!existingKey.equals(cleanPath)) {
                            builder.add(existingKey, target.get(existingKey));
                        }
                    }
                    return builder.build();
                } else {
                    // Path doesn't exist
                    throw createPathNotFoundException("Remove", path);
                }
            }
        }
        // Path doesn't exist
        throw createPathNotFoundException("Remove", path);
    }

    private JsonObject applyRemoveFromNestedObject(JsonObject target, String path) {
        String[] pathParts = path.split("/", 2);
        String currentKey = pathParts[0];
        String remainingPath = pathParts.length > 1 ? pathParts[1] : "";

        JsonObjectBuilder builder = Json.createObjectBuilder();

        // Check if the current key exists
        if (!target.containsKey(currentKey)) {
            // According to RFC 6902, remove operation should fail if path doesn't exist
            throw createPathNotFoundException("Remove", "/" + currentKey);
        }

        // Copy all existing fields
        for (String existingKey : target.keySet()) {
            if (existingKey.equals(currentKey)) {
                // This key already exists - need to recurse into it
                JsonValue existingValue = target.get(existingKey);
                if (existingValue instanceof JsonObject jobj) {
                    // Recursively apply the remove operation to the nested object
                    JsonObject nestedResult = applyRemoveFromNestedObject(jobj, remainingPath);
                    builder.add(currentKey, nestedResult);
                } else {
                    // The existing value is not an object - can't remove from it
                    throw createPathNotFoundException("Remove", "/" + path);
                }
            } else {
                builder.add(existingKey, target.get(existingKey));
            }
        }

        return builder.build();
    }

    private JsonArray applyRemoveFromArray(JsonArray target, String path) {
        // Simple implementation - only handle array indices
        if (path.startsWith("/")) {
            String indexStr = path.substring(1);
            try {
                int index = Integer.parseInt(indexStr);
                if (index >= 0 && index < target.size()) {
                    List<JsonValue> elements = new ArrayList<>();
                    // Copy all elements except the one at the specified index
                    for (int i = 0; i < target.size(); i++) {
                        if (i != index) {
                            elements.add(target.get(i));
                        }
                    }
                    return JsonArrayImpl.of(elements);
                }
            } catch (NumberFormatException e) {
                // Not a valid array index - path doesn't exist
                throw createPathNotFoundException("Remove", path);
            }
        }
        // Path doesn't exist
        throw createPathNotFoundException("Remove", path);
    }

    private JsonStructure applyReplace(JsonStructure target, String path, JsonValue value) {
        if (target instanceof JsonObject jobj) {
            return applyReplaceToObject(jobj, path, value);
        } else if (target instanceof JsonArray jarr) {
            return applyReplaceToArray(jarr, path, value);
        }
        return target;
    }

    private JsonObject applyReplaceToObject(JsonObject target, String path, JsonValue value) {
        if (path.startsWith("/")) {
            String cleanPath = path.substring(1);

            if (cleanPath.contains("/")) {
                // Nested path - need to recurse into nested objects
                return applyReplaceToNestedObject(target, cleanPath, value);
            } else {
                // Simple root level path
                // Replace operation must target an existing value
                if (!target.containsKey(cleanPath)) {
                    // According to RFC 6902, replace should fail if path doesn't exist
                    throw createPathNotFoundException("Replace", path);
                }

                JsonObjectBuilder builder = Json.createObjectBuilder();
                // Copy all existing fields
                for (String existingKey : target.keySet()) {
                    if (existingKey.equals(cleanPath)) {
                        builder.add(cleanPath, value); // Replace with new value
                    } else {
                        builder.add(existingKey, target.get(existingKey));
                    }
                }
                return builder.build();
            }
        }
        return target;
    }

    private JsonObject applyReplaceToNestedObject(JsonObject target, String path, JsonValue value) {
        String[] pathParts = path.split("/", 2);
        String currentKey = pathParts[0];
        String remainingPath = pathParts.length > 1 ? pathParts[1] : "";

        JsonObjectBuilder builder = Json.createObjectBuilder();

        // Copy all existing fields
        for (String existingKey : target.keySet()) {
            if (existingKey.equals(currentKey)) {
                // This key already exists - need to recurse into it
                JsonValue existingValue = target.get(existingKey);
                if (existingValue instanceof JsonObject jobj) {
                    // Recursively apply the replace operation to the nested object
                    JsonObject nestedResult = applyReplaceToNestedObject(jobj, remainingPath, value);
                    builder.add(currentKey, nestedResult);
                } else {
                    // The existing value is not an object - can't replace in it
                    throw createPathNotFoundException("Replace", "/" + path);
                }
            } else {
                builder.add(existingKey, target.get(existingKey));
            }
        }

        // If we get here, the path doesn't exist
        throw createPathNotFoundException("Replace", "/" + path);
    }

    private JsonArray applyReplaceToArray(JsonArray target, String path, JsonValue value) {
        // Simple implementation - only handle array indices
        if (path.startsWith("/")) {
            String indexStr = path.substring(1);
            try {
                int index = Integer.parseInt(indexStr);
                if (index >= 0 && index < target.size()) {
                    List<JsonValue> elements = new ArrayList<>();
                    for (int i = 0; i < target.size(); i++) {
                        if (i == index) {
                            elements.add(value); // Replace element
                        } else {
                            elements.add(target.get(i));
                        }
                    }
                    return JsonArrayImpl.of(elements);
                } else {
                    // Index out of bounds - replace operation must target existing element
                    throw new JsonException("Replace operation failed: array index out of bounds " + index);
                }
            } catch (NumberFormatException e) {
                // Not a valid array index
                throw new JsonException("Replace operation failed: invalid array index " + indexStr);
            }
        }
        return target;
    }

    private JsonStructure applyMove(JsonStructure target, String path, String from) {
        // Check if this is a move within the same array
        if (target instanceof JsonArray && isArrayPath(path) && isArrayPath(from)) {
            return applyMoveWithinArray((JsonArray) target, path, from);
        }

        // Get the value from the "from" location
        JsonValue valueToMove = getValueAtPath(target, from);
        if (valueToMove == null) {
            throw new JsonException("Move operation failed: no value found at path " + from);
        }

        // Remove from the "from" location
        JsonStructure resultAfterRemove = applyRemove(target, from);

        // Add to the "path" location
        return applyAdd(resultAfterRemove, path, valueToMove);
    }

    private boolean isArrayPath(String path) {
        return JsonPathUtils.isArrayPath(path);
    }

    private JsonArray applyMoveWithinArray(JsonArray target, String path, String from) {
        // Parse the from and to indices
        int fromIndex = parseArrayIndex(from, target.size());
        int toIndex = parseArrayIndex(path, target.size());

        // Validate indices
        if (fromIndex < 0 || fromIndex >= target.size()) {
            throw new JsonException("Move operation failed: from index " + fromIndex + " out of bounds");
        }

        if (toIndex < 0 || toIndex > target.size()) {
            throw new JsonException("Move operation failed: to index " + toIndex + " out of bounds");
        }

        // If moving to the same position, return unchanged
        if (fromIndex == toIndex) {
            return target;
        }

        List<JsonValue> elements = new ArrayList<>();
        JsonValue movedElement = target.get(fromIndex);

        // Simple approach: copy all elements, then insert the moved element at the correct position
        for (int i = 0; i < target.size(); i++) {
            if (i != fromIndex) {
                elements.add(target.get(i));
            }
        }
        int insertPosition = toIndex;

        // Ensure the insert position is within bounds
        if (insertPosition > elements.size()) {
            insertPosition = elements.size();
        }

        elements.add(insertPosition, movedElement);

        return JsonArrayImpl.of(elements);
    }

    private int parseArrayIndex(String path, int arraySize) {
        return JsonPathUtils.parseArrayIndex(path, arraySize);
    }

    private JsonStructure applyCopy(JsonStructure target, String path, String from) {
        // Special case: copying from root "/" to create circular references is not allowed
        if ("/".equals(from) && target instanceof JsonArray jarr) {
            throw new JsonException("Copy operation failed: cannot copy from root path '/' when target is an array");
        }

        // Get the value from the "from" location
        JsonValue valueToCopy = getValueAtPath(target, from);
        if (valueToCopy == null) {
            throw new JsonException("Copy operation failed: no value found at path " + from);
        }

        // Add to the "path" location
        return applyAdd(target, path, valueToCopy);
    }

    private void applyTest(JsonStructure target, String path, JsonValue value) {
        // Test operation verifies that the value at the specified path matches the given value
        JsonValue actualValue = getValueAtPath(target, path);
        if (actualValue == null) {
            throw new JsonException("Test failed: expected " + value + " but found null at path " + path);
        }
        if (!actualValue.equals(value)) {
            throw new JsonException(
                    "Test failed: expected " + value + " but found " + actualValue + " at path " + path);
        }
    }

    private JsonValue getValueAtPath(JsonStructure target, String path) {
        // Empty path or "/" refers to the entire document
        if (path == null || path.isEmpty()) {
            return target;
        }

        if (target instanceof JsonObject jobj) {
            return getValueFromObject(jobj, path);
        } else if (target instanceof JsonArray jarr) {
            return getValueFromArray(jarr, path);
        }
        return null;
    }

    private JsonValue getValueFromObject(JsonObject target, String path) {
        if (path.startsWith("/")) {
            String cleanPath = path.substring(1);

            if (cleanPath.contains("/")) {
                // Nested path - need to recurse into nested objects
                return getValueFromNestedObject(target, cleanPath);
            } else {
                // Simple root level path
                return target.get(cleanPath);
            }
        }
        return null;
    }

    private JsonValue getValueFromNestedObject(JsonObject target, String path) {
        String[] pathParts = JsonPathUtils.splitPath(path);
        String currentKey = pathParts[0];
        String remainingPath = pathParts[1];

        if (target.containsKey(currentKey)) {
            JsonValue existingValue = target.get(currentKey);
            if (existingValue instanceof JsonObject jobj) {
                // Recursively get the value from the nested object
                return getValueFromNestedObject(jobj, remainingPath);
            } else if (existingValue instanceof JsonArray array && JsonPathUtils.isNumeric(remainingPath)) {
                // Handle array indexing in nested paths
                try {
                    int index = Integer.parseInt(remainingPath);
                    if (index >= 0 && index < array.size()) {
                        return array.get(index);
                    }
                } catch (NumberFormatException e) {
                    // Not a valid array index
                }
            }
        }

        return null;
    }

    private JsonValue getValueFromArray(JsonArray target, String path) {
        // Simple implementation - only handle array indices
        if (path.startsWith("/")) {
            String indexStr = path.substring(1);
            try {
                int index = Integer.parseInt(indexStr);
                if (index >= 0 && index < target.size()) {
                    return target.get(index);
                }
            } catch (NumberFormatException e) {
                // Not a valid array index
            }
        }
        return null;
    }

    @Override
    public JsonArray toJsonArray() {
        return operations;
    }

    /**
     * Creates a JsonException for path not found failures.
     * This is a convenience method for the most common case where messageType is "path does not exist".
     *
     * @param operationName the name of the operation (e.g., "Remove", "Replace")
     * @param path          the path that does not exist
     * @return a JsonException with the appropriate message
     */
    private JsonException createPathNotFoundException(String operationName, String path) {
        return new JsonException(operationName + " operation failed: path does not exist at path " + path);
    }
}
