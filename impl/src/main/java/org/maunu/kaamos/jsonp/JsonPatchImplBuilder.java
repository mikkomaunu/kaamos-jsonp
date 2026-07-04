/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Basic implementation of JSON Patch Builder (RFC 6902)
 *
 * @author Mikko Maunu
 */
class JsonPatchImplBuilder implements JsonPatchBuilder {
    private final List<JsonObject> operations = new ArrayList<>();

    @Override
    public JsonPatchBuilder add(String path, JsonValue value) {
        operations.add(createOperation(JsonPatch.Operation.ADD, path, value));
        return this;
    }

    @Override
    public JsonPatchBuilder add(String path, String value) {
        operations.add(createOperation(JsonPatch.Operation.ADD, path, Json.createValue(value)));
        return this;
    }

    @Override
    public JsonPatchBuilder add(String path, int value) {
        operations.add(createOperation(JsonPatch.Operation.ADD, path, Json.createValue(value)));
        return this;
    }

    @Override
    public JsonPatchBuilder add(String path, boolean value) {
        operations.add(createOperation(JsonPatch.Operation.ADD, path, value ? JsonValue.TRUE : JsonValue.FALSE));
        return this;
    }

    @Override
    public JsonPatchBuilder remove(String path) {
        operations.add(createOperation(JsonPatch.Operation.REMOVE, path, null));
        return this;
    }

    @Override
    public JsonPatchBuilder replace(String path, JsonValue value) {
        operations.add(createOperation(JsonPatch.Operation.REPLACE, path, value));
        return this;
    }

    @Override
    public JsonPatchBuilder replace(String path, String value) {
        operations.add(createOperation(JsonPatch.Operation.REPLACE, path, Json.createValue(value)));
        return this;
    }

    @Override
    public JsonPatchBuilder replace(String path, int value) {
        operations.add(createOperation(JsonPatch.Operation.REPLACE, path, Json.createValue(value)));
        return this;
    }

    @Override
    public JsonPatchBuilder replace(String path, boolean value) {
        operations.add(createOperation(JsonPatch.Operation.REPLACE, path, value ? JsonValue.TRUE : JsonValue.FALSE));
        return this;
    }

    @Override
    public JsonPatchBuilder move(String path, String from) {
        JsonObject operation = Json.createObjectBuilder().add("op", JsonPatch.Operation.MOVE.operationName()).add("path", path).add("from", from).build();
        operations.add(operation);
        return this;
    }

    @Override
    public JsonPatchBuilder copy(String path, String from) {
        JsonObject operation = Json.createObjectBuilder().add("op", JsonPatch.Operation.COPY.operationName()).add("path", path).add("from", from).build();
        operations.add(operation);
        return this;
    }

    @Override
    public JsonPatchBuilder test(String path, JsonValue value) {
        operations.add(createOperation(JsonPatch.Operation.TEST, path, value));
        return this;
    }

    @Override
    public JsonPatchBuilder test(String path, String value) {
        operations.add(createOperation(JsonPatch.Operation.TEST, path, Json.createValue(value)));
        return this;
    }

    @Override
    public JsonPatchBuilder test(String path, int value) {
        operations.add(createOperation(JsonPatch.Operation.TEST, path, Json.createValue(value)));
        return this;
    }

    @Override
    public JsonPatchBuilder test(String path, boolean value) {
        operations.add(createOperation(JsonPatch.Operation.TEST, path, value ? JsonValue.TRUE : JsonValue.FALSE));
        return this;
    }

    @Override
    public JsonPatch build() {
        JsonArrayBuilder arrayBuilder = Json.createArrayBuilder();
        operations.forEach(arrayBuilder::add);
        return new JsonPatchImpl(arrayBuilder.build());
    }

    private JsonObject createOperation(JsonPatch.Operation op, String path, JsonValue value) {
        JsonObjectBuilder builder = new JsonObjectBuilderImpl().add("op", op.operationName()).add("path", path);
        if (value != null) {
            builder.add("value", value);
        }
        return builder.build();
    }
}
