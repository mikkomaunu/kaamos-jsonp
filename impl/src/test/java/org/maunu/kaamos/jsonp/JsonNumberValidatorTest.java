/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for JsonNumberValidator.
 * Tests cover RFC 8259 JSON number grammar compliance.
 * 
 * @author Mikko Maunu
 */
class JsonNumberValidatorTest {

    // ==================== VALID NUMBERS ====================

    @Test
    void testValidNumbers() {
        List<String> validNumbers = List.of(
            // Zero variants
            "0",
            "-0",
            "0.0",
            "-0.0",
            
            // Simple integers
            "1",
            "123",
            "-1",
            "-123",
            
            // Large integers
            "9007199254740991",  // Max safe integer
            "-9007199254740991",
            
            // Decimals
            "0.1",
            "1.0",
            "1.23",
            "123.456",
            "-1.23",
            "-123.456",
            
            // Decimals with leading zero
            "0.123",
            "-0.123",
            
            // Exponents
            "1e10",
            "1E10",
            "1e+10",
            "1E+10",
            "1e-10",
            "1E-10",
            
            // Negative exponents
            "-1e10",
            "-1E10",
            "-1e+10",
            "-1E+10",
            "-1e-10",
            "-1E-10",
            
            // Decimal with exponent
            "1.23e10",
            "1.23E10",
            "1.23e+10",
            "1.23E+10",
            "1.23e-10",
            "1.23E-10",
            "-1.23e10",
            "-1.23E10",
            
            // Edge cases
            "0e0",
            "0e1",
            "0e-1",
            "1e0",
            "0.0e0",
            
            // Multiple digits in exponent
            "1e123",
            "1e-123",
            "1.2e123",
            
            // Large exponents
            "1e308",
            "1e-308",
            
            // Many decimal places
            "0.12345678901234567890",
            "123.45678901234567890"
        );
        
        for (String number : validNumbers) {
            assertTrue(JsonNumberValidator.isValidJsonNumber(number),
                    "Should be valid: " + number);
        }
    }

    // ==================== INVALID NUMBERS ====================

    @Test
    void testInvalidNumbers() {
        List<String> invalidNumbers = List.of(
            // Empty and whitespace
            "",
            " ",
            "  ",
            
            // Just signs
            "+",
            "-",
            "+-",
            
            // NaN and Infinity
            "NaN",
            "nan",
            "NAN",
            "Infinity",
            "infinity",
            "INFINITY",
            "-Infinity",
            "-infinity",
            "+Infinity",
            "+infinity",
            
            // Hexadecimal
            "0x123",
            "0X123",
            "-0x123",
            "0x0",
            
            // Octal (leading zero with additional digits)
            "0123",
            "00",
            "01",
            "07",
            "-0123",
            
            // Leading plus sign
            "+1",
            "+123",
            "+1.23",
            "+1e10",
            
            // Incomplete fraction
            "1.",
            "-1.",
            ".123",
            
            // Incomplete exponent
            "1e",
            "1E",
            "1e+",
            "1e-",
            "1E+",
            "1E-",
            "-1e",
            "-1e+",
            "-1e-",
            
            // Multiple decimal points
            "1.2.3",
            "1..2",
            ".1.2",
            
            // Multiple exponents
            "1e1e1",
            "1e1E1",
            
            // Multiple signs
            "--1",
            "-+1",
            "+-1",
            
            // Exponent without integer
            "e10",
            "E10",
            "-e10",
            
            // Invalid characters
            "1a",
            "1a2",
            "1.2a",
            "1e1a",
            "1e1 0",
            "1,234",
            "1 234",
            "1_234",
            
            // Underscores (not allowed in JSON)
            "1_000",
            "1_000.5",
            "1e1_0",
            
            // Special characters
            "1.23#",
            "1.23$",
            
            // Letters in number
            "abc",
            "123abc",
            "abc123",
            
            // Whitespace in number
            "1 2",
            "1. 2",
            "1 .2",
            "1 e2",
            "1e 2",
            
            // Zero with invalid suffix
            "0x",
            "0X",
            "0b1",
            "0o7"
        );
        
        for (String number : invalidNumbers) {
            assertFalse(JsonNumberValidator.isValidJsonNumber(number),
                    "Should be invalid: " + number);
        }
    }

    // ==================== EDGE CASES ====================

    @Test
    void testEmptyString() {
        assertFalse(JsonNumberValidator.isValidJsonNumber(""));
    }

    @Test
    void testNull() {
        assertThrows(NullPointerException.class, () -> 
            JsonNumberValidator.isValidJsonNumber(null));
    }

    @Test
    void testSingleZero() {
        assertTrue(JsonNumberValidator.isValidJsonNumber("0"));
    }

    @Test
    void testNegativeZero() {
        assertTrue(JsonNumberValidator.isValidJsonNumber("-0"));
    }

    @Test
    void testLeadingZeroInvalid() {
        assertFalse(JsonNumberValidator.isValidJsonNumber("01"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("00"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("0123"));
    }

    @Test
    void testZeroWithDecimalValid() {
        assertTrue(JsonNumberValidator.isValidJsonNumber("0.0"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("0.1"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("0.123"));
    }

    @Test
    void testZeroWithExponentValid() {
        assertTrue(JsonNumberValidator.isValidJsonNumber("0e0"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("0e1"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("0e-1"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("0E0"));
    }

    @Test
    void testCaseInsensitiveExponent() {
        assertTrue(JsonNumberValidator.isValidJsonNumber("1e10"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E10"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1e+10"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E+10"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1e-10"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E-10"));
    }

    @Test
    void testExponentWithSign() {
        assertTrue(JsonNumberValidator.isValidJsonNumber("1e+10"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E-10"));
    }

    @Test
    void testExponentRequiresDigits() {
        assertFalse(JsonNumberValidator.isValidJsonNumber("1e+"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("1e-"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("1E+"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("1E-"));
    }

    @Test
    void testDecimalRequiresDigitsAfterDot() {
        assertFalse(JsonNumberValidator.isValidJsonNumber("1."));
        assertFalse(JsonNumberValidator.isValidJsonNumber("-1."));
    }

    @Test
    void testNoLeadingPlus() {
        assertFalse(JsonNumberValidator.isValidJsonNumber("+1"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("+123"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("+1.23"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("+1e10"));
    }

    @Test
    void testNumericOnly() {
        // Ensure only numeric characters are accepted
        for (char c = 'A'; c <= 'Z'; c++) {
            if (c == 'E') continue; // E is valid in exponent
            String num = "1" + c + "2";
            assertFalse(JsonNumberValidator.isValidJsonNumber(num),
                    "Should reject: " + num);
        }
        for (char c = 'a'; c <= 'z'; c++) {
            if (c == 'e') continue; // e is valid in exponent
            String num = "1" + c + "2";
            assertFalse(JsonNumberValidator.isValidJsonNumber(num),
                    "Should reject: " + num);
        }
    }

    // ==================== RFC 8259 COMPLIANCE ====================

    @Test
    void testRfc8259Examples() {
        // Examples from RFC 8259 Appendix C
        // Valid numbers from RFC
        assertTrue(JsonNumberValidator.isValidJsonNumber("0"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("-1"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1.5"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("-1.5"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1e2"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E2"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E+2"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("1E-2"));
        assertTrue(JsonNumberValidator.isValidJsonNumber("-1E2"));
    }

    @Test
    void testRfc8259InvalidExamples() {
        // Numbers that are NOT valid JSON per RFC 8259
        assertFalse(JsonNumberValidator.isValidJsonNumber("NaN"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("Infinity"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("-Infinity"));
        assertFalse(JsonNumberValidator.isValidJsonNumber("+Infinity"));
        
        // Hexadecimal not allowed
        assertFalse(JsonNumberValidator.isValidJsonNumber("0x123"));
        
        // Octal not allowed (leading zero)
        assertFalse(JsonNumberValidator.isValidJsonNumber("0123"));
        
        // No leading plus
        assertFalse(JsonNumberValidator.isValidJsonNumber("+1"));
    }

    // ==================== UTILITY CLASS PROPERTIES ====================

    @Test
    void testPrivateConstructor() {
        assertThrows(Exception.class, () -> {
            // Use reflection to try to instantiate
            try {
                java.lang.reflect.Constructor<?> constructor = 
                    JsonNumberValidator.class.getDeclaredConstructor();
                constructor.setAccessible(true);
                constructor.newInstance();
            } catch (Exception e) {
                throw e;
            }
        });
    }
}
