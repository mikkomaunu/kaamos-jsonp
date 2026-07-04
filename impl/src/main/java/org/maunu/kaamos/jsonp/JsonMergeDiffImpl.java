/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonValue;
import jakarta.json.JsonValue.ValueType;

import java.util.HashSet;
import java.util.Set;

/**
 * Implementation of JSON Merge Diff - creates a merge patch that represents the difference between source and target
 * JSON values.
 *
 * @author Mikko Maunu
 */
class JsonMergeDiffImpl extends JsonMergePatchImpl {

    public JsonMergeDiffImpl(JsonValue source, JsonValue target) {
        super(createDiffPatch(source, target));
    }

    private static JsonValue createDiffPatch(JsonValue source, JsonValue target) {
        if (source.getValueType() != ValueType.OBJECT || target.getValueType() != ValueType.OBJECT) {
            return target;
        }

        JsonObject sourceObj = (JsonObject) source;
        JsonObject targetObj = (JsonObject) target;

        JsonObjectBuilder diffBuilder = Json.createObjectBuilder();

        // Find keys that exist in source but not in target (should be set to null)
        Set<String> allKeys = new HashSet<>(sourceObj.keySet());
        allKeys.addAll(targetObj.keySet());

        for (String key : allKeys) {
            if (!targetObj.containsKey(key)) {
                // Key removed in target
                diffBuilder.add(key, JsonValue.NULL);
            } else if (!sourceObj.containsKey(key)) {
                // Key added in target
                diffBuilder.add(key, targetObj.get(key));
            } else {
                // Key exists in both, compare values
                JsonValue sourceValue = sourceObj.get(key);
                JsonValue targetValue = targetObj.get(key);

                if (!sourceValue.equals(targetValue)) {
                    if (sourceValue.getValueType() == ValueType.OBJECT
                            && targetValue.getValueType() == ValueType.OBJECT) {
                        // Both are objects, recursively create diff
                        JsonValue nestedDiff = createDiffPatch(sourceValue, targetValue);
                        diffBuilder.add(key, nestedDiff);
                    } else {
                        // Values are different, use target value
                        diffBuilder.add(key, targetValue);
                    }
                }
            }
        }
        return diffBuilder.build();
    }

}
