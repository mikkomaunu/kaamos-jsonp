/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.stream.JsonLocation;

/**
 * Record implementation of JsonLocation for parser.
 *
 * @author Mikko Maunu
 */
record JsonLocationRecord(long lineNumber, long columnNumber) implements JsonLocation {

    @Override
    public long getLineNumber() {
        return lineNumber;
    }

    @Override
    public long getColumnNumber() {
        return columnNumber;
    }

    @Override
    public long getStreamOffset() {
        return -1; // Stream offset is not tracked
    }
}
