/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonNumber;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

/**
 * Implementation of JsonNumber for BigDecimal values.
 *
 * @author Mikko Maunu
 */
final class JsonNumberBigDecimal extends JsonNumberBase {
    private final BigDecimal value;

    private JsonNumberBigDecimal(BigDecimal value) {
        this.value = Objects.requireNonNull(value, "value cannot be null");
    }

    public static JsonNumber of(BigDecimal value) {
        return new JsonNumberBigDecimal(value);
    }

    public static JsonNumber of(double value) {
        BigDecimal bd = new BigDecimal(Double.toString(value));
        return JsonNumberBigDecimal.of(bd);
    }

    @Override
    public boolean isIntegral() {
        return value.stripTrailingZeros().scale() <= 0;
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
        return value.toBigInteger();
    }

    @Override
    public BigInteger bigIntegerValueExact() {
        return value.toBigIntegerExact();
    }

    @Override
    public BigDecimal bigDecimalValue() {
        return value;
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
