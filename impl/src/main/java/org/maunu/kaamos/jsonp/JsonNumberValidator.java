/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

/**
 * Utility class for validating JSON number strings according to RFC 8259.
 *
 * <p>JSON number grammar (RFC 8259):</p>
 * <pre>
 * number = [ minus ] int [ frac ] [ exp ]
 * int    = zero / ( digit1-9 *DIGIT )
 * frac   = decimal-point 1*DIGIT
 * exp    = e [ minus / plus ] 1*DIGIT
 * </pre>
 *
 * @author Mikko Maunu
 */
public final class JsonNumberValidator {

    /**
     * Private constructor to prevent instantiation of utility class.
     */
    private JsonNumberValidator() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Validates a string as a JSON number per RFC 8259.
     * This is faster than regex-based validation with zero object allocation.
     *
     * @param str the string to validate
     * @return true if the string is a valid JSON number, false otherwise
     */
    public static boolean isValidJsonNumber(String str) {
        final int len = str.length();
        if (len == 0) {
            return false;
        }

        // Fast reject NaN, Infinity: check length first to avoid equalsIgnoreCase overhead
        if (len == 3 && str.equalsIgnoreCase("NaN")) return false;
        if (len == 8 && str.equalsIgnoreCase("Infinity")) return false;
        if (len == 9 && (str.equalsIgnoreCase("-Infinity") || str.equalsIgnoreCase("+Infinity"))) return false;

        int i = 0;

        // Optional minus sign
        if (str.charAt(i) == '-') {
            if (len == 1) return false;
            i++;
        }

        // === INTEGER PART ===
        char c = str.charAt(i);
        if (c == '0') {
            i++;
            // After "0", next must be '.', 'e', 'E', or end of string
            if (i < len) {
                c = str.charAt(i);
                if (c != '.' && c != 'e' && c != 'E') {
                    return false; // e.g., "0123" is invalid (leading zero)
                }
            }
        } else if (c >= '1' && c <= '9') {
            i++;
            // Consume remaining digits
            while (i < len && (c = str.charAt(i)) >= '0' && c <= '9') {
                i++;
            }
        } else {
            return false; // Doesn't start with digit
        }

        // === FRACTION PART (optional) ===
        if (i < len && str.charAt(i) == '.') {
            i++;
            if (i >= len) return false;
            c = str.charAt(i);
            if (c < '0' || c > '9') return false;
            // Consume all fraction digits
            while (i < len && (c = str.charAt(i)) >= '0' && c <= '9') {
                i++;
            }
        }

        // === EXPONENT PART (optional) ===
        if (i < len) {
            c = str.charAt(i);
            if (c == 'e' || c == 'E') {
                i++;
                if (i >= len) return false;
                c = str.charAt(i);
                if (c == '+' || c == '-') {
                    i++;
                    if (i >= len) return false;
                    c = str.charAt(i);
                }
                // Must have at least one digit after e[+-]
                if (c < '0' || c > '9') return false;
                // Consume all exponent digits
                while (i < len && (c = str.charAt(i)) >= '0' && c <= '9') {
                    i++;
                }
            }
        }

        // Must have consumed entire string
        return i == len;
    }
}
