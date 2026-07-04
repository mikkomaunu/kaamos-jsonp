/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.util.List;
import java.util.Objects;


/**
 * Implementation of JsonPointer for JSON Pointer (RFC 6901) operations.
 *
 * @author Mikko Maunu
 */
class JsonPointerImpl implements JsonPointer {

    private final String pointerString;
    private final List<String> tokens;

    public JsonPointerImpl(String pointerString) {
        this.pointerString = Objects.requireNonNull(pointerString, "pointerString cannot be null");
        this.tokens = parsePointerString(pointerString);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof JsonPointerImpl other && pointerString.equals(other.pointerString);
    }

    @Override
    public int hashCode() {
        return pointerString.hashCode();
    }

    @Override
    public String toString() {
        return pointerString;
    }

    @Override
    public <T extends JsonStructure> T add(T target, JsonValue value) {
        return modifyStructure(target, value, Operation.ADD);
    }

    @Override
    public <T extends JsonStructure> T remove(T target) {
        return modifyStructure(target, null, Operation.REMOVE);
    }

    @Override
    public <T extends JsonStructure> T replace(T target, JsonValue value) {
        return modifyStructure(target, value, Operation.REPLACE);
    }

    @Override
    public boolean containsValue(JsonStructure target) {
        try {
            getValue(target);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public JsonValue getValue(JsonStructure target) {
        if (tokens.isEmpty()) {
            return target;
        }
        return navigateAndGet(target);
    }

    @SuppressWarnings("unchecked")
    private <T extends JsonStructure> T modifyStructure(T target, JsonValue value, Operation op) {
        if (tokens.isEmpty()) {
            return handleRootModification(target, value, op);
        }
        JsonStructure parent = navigateToParent(target);
        String lastToken = tokens.getLast();
        return (T) modifyAtToken(parent, lastToken, value, op);
    }

    @SuppressWarnings("unchecked")
    private <T extends JsonStructure> T handleRootModification(T target, JsonValue value, Operation op) {
        return switch (op) {
            case ADD -> {
                if (value instanceof JsonStructure s) yield (T) s;
                throw new JsonException("Cannot replace document with non-structure value");
            }
            case REMOVE -> throw new JsonException("Cannot remove the entire document");
            case REPLACE -> throw new JsonException("Cannot replace the entire document");
        };
    }

    private JsonStructure modifyAtToken(JsonStructure parent, String token, JsonValue value, Operation op) {
        return switch (parent) {
            case JsonObject obj -> modifyObject(obj, token, value, op);
            case JsonArray arr -> modifyArray(arr, token, value, op);
            default -> parent;
        };
    }

    private JsonObject modifyObject(JsonObject obj, String key, JsonValue value, Operation op) {
        return switch (op) {
            case ADD -> Json.createObjectBuilder(obj).add(key, value).build();
            case REMOVE -> {
                if (!obj.containsKey(key)) throw new JsonException("Key not found: " + key);
                yield Json.createObjectBuilder(obj).remove(key).build();
            }
            case REPLACE -> {
                if (!obj.containsKey(key)) throw new JsonException("Key not found: " + key);
                yield Json.createObjectBuilder(obj).add(key, value).build();
            }
        };
    }

    private JsonArray modifyArray(JsonArray arr, String indexStr, JsonValue value, Operation op) {
        int index = JsonPathUtils.parseArrayIndex(indexStr, op == Operation.ADD);
        int actualIndex = index == -1 ? arr.size() : index;

        if (op == Operation.ADD) {
            if (actualIndex < 0 || actualIndex > arr.size()) {
                throw new JsonException("Array index out of bounds: " + actualIndex);
            }
        } else {
            if (index < 0 || index >= arr.size()) {
                throw new JsonException("Array index out of bounds: " + index);
            }
            actualIndex = index;
        }

        JsonArrayBuilder builder = Json.createArrayBuilder();
        for (int i = 0; i < arr.size(); i++) {
            if (op == Operation.REMOVE && i == actualIndex) continue;
            if (op == Operation.REPLACE && i == actualIndex) {
                builder.add(value);
                continue;
            }
            if (op == Operation.ADD && i == actualIndex) builder.add(value);
            builder.add(arr.get(i));
        }
        if (op == Operation.ADD && actualIndex == arr.size()) builder.add(value);
        return builder.build();
    }

    private JsonValue navigateAndGet(JsonStructure current) {
        JsonStructure struct = current;
        for (int i = 0; i < tokens.size() - 1; i++) {
            struct = navigateStep(struct, tokens.get(i));
        }
        return getValueAtToken(struct, tokens.getLast());
    }

    private JsonValue getValueAtToken(JsonStructure current, String token) {
        return switch (current) {
            case JsonObject obj -> {
                if (!obj.containsKey(token)) throw new JsonException("No value found at pointer: " + this);
                yield obj.get(token);
            }
            case JsonArray arr -> {
                int index = JsonPathUtils.parseArrayIndex(token, false);
                if (index < 0 || index >= arr.size()) {
                    throw new JsonException("Array index out of bounds: " + index);
                }
                yield arr.get(index);
            }
            default -> throw new JsonException("Unexpected structure type at token: " + token);
        };
    }

    private JsonStructure navigateStep(JsonStructure current, String token) {
        return switch (current) {
            case JsonObject obj -> {
                if (!obj.containsKey(token)) throw new JsonException("No value found at pointer: " + this);
                JsonValue val = obj.get(token);
                if (val instanceof JsonStructure s) yield s;
                throw new JsonException("Cannot navigate through non-structure value at token: " + token);
            }
            case JsonArray arr -> {
                int index = JsonPathUtils.parseArrayIndex(token, false);
                if (index < 0 || index >= arr.size()) {
                    throw new JsonException("Array index out of bounds: " + index);
                }
                JsonValue val = arr.get(index);
                if (val instanceof JsonStructure s) yield s;
                throw new JsonException("Cannot navigate through non-structure value at index: " + index);
            }
            default -> throw new JsonException("Unexpected structure type at token: " + token);
        };
    }


    private JsonStructure navigateToParent(JsonStructure target) {
        if (tokens.size() <= 1) return target;
        JsonStructure current = target;
        for (int i = 0; i < tokens.size() - 1; i++) {
            current = navigateStep(current, tokens.get(i));
        }
        return current;
    }

    private List<String> parsePointerString(String pointerString) {
        if (pointerString.isEmpty()) return List.of();
        if (pointerString.equals("/")) return List.of("");
        String noLead = pointerString.startsWith("/") ? pointerString.substring(1) : pointerString;
        return List.of(noLead.split("/")).stream()
                .filter(s -> !s.isEmpty())
                .map(this::unescapeToken)
                .toList();
    }

    private String unescapeToken(String token) {
        return token.replace("~1", "/").replace("~0", "~");
    }

    private enum Operation {ADD, REMOVE, REPLACE}
}
