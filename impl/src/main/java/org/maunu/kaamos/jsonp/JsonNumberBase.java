/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonNumber;

/**
 * Abstract sealed base class for JsonNumber implementations providing common functionality. Permits only specific
 * implementations to ensure type safety and exhaustiveness.
 *
 * @author Mikko Maunu
 */
abstract sealed class JsonNumberBase implements JsonNumber
        permits JsonNumberInt, JsonNumberLong, JsonNumberBigInteger, JsonNumberBigDecimal {

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof JsonNumber other) {
            return other.bigDecimalValue().equals(this.bigDecimalValue());
        }

        return false;
    }

    @Override
    public int hashCode() {
        return bigDecimalValue().hashCode();
    }

    @Override
    public ValueType getValueType() {
        return ValueType.NUMBER;
    }

}
