/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * Implementation of JsonNumber for int values.
 *
 * @author Mikko Maunu
 */
final class JsonNumberInt extends JsonNumberBase {
    private final int value;
    private BigDecimal bigDecimalCache;

    private JsonNumberInt(int value) {
        this.value = value;
    }

    public static JsonNumberInt of(int value) {
        return new JsonNumberInt(value);
    }

    @Override
    public boolean isIntegral() {
        return true;
    }

    @Override
    public int intValue() {
        return value;
    }

    @Override
    public int intValueExact() {
        return value;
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
            bigDecimalCache = BigDecimal.valueOf(value);
        }
        return bigDecimalCache;
    }

    @Override
    public double doubleValue() {
        return value;
    }

    @Override
    public String toString() {
        return Integer.toString(value);
    }

    @Override
    public Number numberValue() {
        return value;
    }
}
