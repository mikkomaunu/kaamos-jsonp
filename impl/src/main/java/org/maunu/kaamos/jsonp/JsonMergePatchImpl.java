/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;
import jakarta.json.JsonValue.ValueType;

import java.util.Map;

/**
 * Implementation of JSON Merge Patch as defined by RFC 7396.
 *
 * @author Mikko Maunu
 */
class JsonMergePatchImpl implements JsonMergePatch {

    private final JsonValue patch;

    /**
     * Creates a new JsonMergePatch with the specified patch value.
     *
     * @param patch the JSON Merge Patch value
     */
    public JsonMergePatchImpl(JsonValue patch) {
        this.patch = patch;
    }

    @Override
    public JsonValue apply(JsonValue target) {
        if (patch == null || patch.getValueType() == ValueType.NULL) return target;
        if (patch.getValueType() != ValueType.OBJECT || target.getValueType() != ValueType.OBJECT) return patch;
        return applyMergePatch((JsonObject) target, (JsonObject) patch);
    }

    @Override
    public JsonValue toJsonValue() {
        return patch;
    }

    /**
     * Applies the merge patch to the target object.
     *
     * @param target the target object
     * @param patch  the patch object
     * @return the result of applying the patch
     */
    private JsonValue applyMergePatch(JsonObject target, JsonObject patch) {
        JsonObjectBuilder resultBuilder = Json.createObjectBuilder();

        // Copy all properties from target that are not in patch
        for (Map.Entry<String, JsonValue> entry : target.entrySet()) {
            if (!patch.containsKey(entry.getKey())) {
                resultBuilder.add(entry.getKey(), entry.getValue());
            }
        }

        // Apply patch properties
        for (Map.Entry<String, JsonValue> entry : patch.entrySet()) {
            String key = entry.getKey();
            JsonValue patchValue = entry.getValue();

            if (patchValue.getValueType() == ValueType.NULL) {
                // null value means remove the property
                // Don't add it to the result
                continue;
            }

            if (target.containsKey(key)) {
                JsonValue targetValue = target.get(key);

                if (patchValue.getValueType() == ValueType.OBJECT && targetValue.getValueType() == ValueType.OBJECT) {
                    // Both are objects, recursively merge
                    JsonValue merged = applyMergePatch((JsonObject) targetValue, (JsonObject) patchValue);
                    resultBuilder.add(key, merged);
                } else {
                    // Replace with patch value
                    resultBuilder.add(key, patchValue);
                }
            } else {
                // Property doesn't exist in target, add it
                resultBuilder.add(key, patchValue);
            }
        }

        return resultBuilder.build();
    }
}
