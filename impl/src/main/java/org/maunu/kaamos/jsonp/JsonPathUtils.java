/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonException;

/**
 * Utility class for JSON Pointer path parsing and manipulation.
 *
 * @author Mikko Maunu
 */
final class JsonPathUtils {

    private JsonPathUtils() {
    }

    static int parseArrayIndex(String token, boolean allowAppend) {
        if (token.equals("-")) {
            if (!allowAppend) {
                throw new JsonException("Invalid array index: -");
            }
            return -1;
        }
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException e) {
            throw new JsonException("Invalid array index: " + token);
        }
    }

    static int parseArrayIndex(String path, int arraySize) {
        if (path == null || path.isEmpty() || path.equals("/")) {
            return -1;
        }
        String cleanPath = path.startsWith("/") ? path.substring(1) : path;
        if (cleanPath.equals("-")) {
            return arraySize;
        }
        try {
            return Integer.parseInt(cleanPath);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static boolean isArrayPath(String path) {
        if (path == null || path.isEmpty() || path.equals("/")) return false;
        String cleanPath = path.startsWith("/") ? path.substring(1) : path;
        if (cleanPath.equals("-")) return true;
        try {
            Integer.parseInt(cleanPath);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static String[] splitPath(String path) {
        int idx = path.indexOf('/');
        return idx < 0 ? new String[]{path, ""} : new String[]{path.substring(0, idx), path.substring(idx + 1)};
    }

    static boolean isNumeric(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
