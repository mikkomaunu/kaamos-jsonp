/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

/**
 * Implementation of JsonNumber for BigInteger values.
 *
 * @author Mikko Maunu
 */
final class JsonNumberBigInteger extends JsonNumberBase {
    private final BigInteger value;

    private JsonNumberBigInteger(BigInteger value) {
        this.value = Objects.requireNonNull(value, "value cannot be null");
    }

    /**
     * Factory method that returns a JsonNumberBigInteger instance
     */
    public static JsonNumberBigInteger valueOf(BigInteger value) {
        return new JsonNumberBigInteger(value);
    }

    @Override
    public boolean isIntegral() {
        return true;
    }

    @Override
    public int intValue() {
        return value.intValue();
    }

    @Override
    public int intValueExact() {
        return value.intValueExact();
    }

    @Override
    public long longValue() {
        return value.longValue();
    }

    @Override
    public long longValueExact() {
        return value.longValueExact();
    }

    @Override
    public BigInteger bigIntegerValue() {
        return value;
    }

    @Override
    public BigInteger bigIntegerValueExact() {
        return value;
    }

    @Override
    public BigDecimal bigDecimalValue() {
        return new BigDecimal(value);
    }

    @Override
    public double doubleValue() {
        return value.doubleValue();
    }

    @Override
    public String toString() {
        return value.toString();
    }

    @Override
    public Number numberValue() {
        return value;
    }
}
