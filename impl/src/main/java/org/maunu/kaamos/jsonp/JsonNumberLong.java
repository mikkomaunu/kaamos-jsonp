/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * Implementation of JsonNumber for long values.
 *
 * @author Mikko Maunu
 */
final class JsonNumberLong extends JsonNumberBase {
    private final long value;
    private BigDecimal bigDecimalCache;

    private JsonNumberLong(long value) {
        this.value = value;
    }

    static JsonNumberLong of(long value) {
        return new JsonNumberLong(value);
    }

    @Override
    public boolean isIntegral() {
        return true;
    }

    @Override
    public int intValue() {
        return (int) value;
    }

    @Override
    public int intValueExact() {
        return Math.toIntExact(value);
    }

    @Override
    public long longValue() {
        return value;
    }

    @Override
    public long longValueExact() {
        return value;
    }

    @Override
    public BigInteger bigIntegerValue() {
        return BigInteger.valueOf(value);
    }

    @Override
    public BigInteger bigIntegerValueExact() {
        return BigInteger.valueOf(value);
    }

    @Override
    public BigDecimal bigDecimalValue() {
        if (bigDecimalCache == null) {
            bigDecimalCache = new BigDecimal(value);
        }
        return bigDecimalCache;
    }

    @Override
    public double doubleValue() {
        return value;
    }

    @Override
    public String toString() {
        return Long.toString(value);
    }

    @Override
    public Number numberValue() {
        return value;
    }
}
