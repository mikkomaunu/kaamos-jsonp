/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.maunu.kaamos.jsonp;

import jakarta.json.JsonException;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * InputStream that handles Byte Order Mark (BOM) detection for UTF-8, UTF-16BE, UTF-16LE, and UTF-32. This helps
 * automatically detect the encoding of JSON files.
 *
 * @author Mikko Maunu
 */
final class BOMInputStream extends FilterInputStream {
    /**
     * Supported BOMs and their corresponding charsets
     */
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final byte[] UTF16BE_BOM = {(byte) 0xFE, (byte) 0xFF};
    private static final byte[] UTF16LE_BOM = {(byte) 0xFF, (byte) 0xFE};
    private static final byte[] UTF32BE_BOM = {(byte) 0x00, (byte) 0x00, (byte) 0xFE, (byte) 0xFF};
    private static final byte[] UTF32LE_BOM = {(byte) 0xFF, (byte) 0xFE, (byte) 0x00, (byte) 0x00};
    private final PushbackInputStream pushbackIn;
    private final Charset detectedCharset;

    public BOMInputStream(InputStream in) throws IOException {
        super(new PushbackInputStream(in, 4));
        this.pushbackIn = (PushbackInputStream) super.in;
        this.detectedCharset = detectBOM();
    }

    public Charset getDetectedCharset() {
        return detectedCharset;
    }

    private Charset detectBOM() throws IOException {
        byte[] bom = new byte[4];
        int bytesRead = pushbackIn.read(bom, 0, 4);

        if (bytesRead >= 3 && matches(bom, UTF8_BOM, 3)) {
            return StandardCharsets.UTF_8;
        } else if (bytesRead >= 2 && matches(bom, UTF16BE_BOM, 2)) {
            return StandardCharsets.UTF_16BE;
        } else if (bytesRead >= 2 && matches(bom, UTF16LE_BOM, 2)) {
            return StandardCharsets.UTF_16LE;
        } else if (bytesRead >= 4 && matches(bom, UTF32BE_BOM, 4)) {
            return Charset.forName("UTF-32BE");
        } else if (bytesRead >= 4 && matches(bom, UTF32LE_BOM, 4)) {
            return Charset.forName("UTF-32LE");
        } else if (bytesRead > 0) {
            // No BOM found, try to detect encoding based on byte patterns
            // This is a heuristic approach for the TCK tests
            // Check UTF-32 first since it's more specific than UTF-16

            // Check for UTF-32LE pattern: non-zero byte followed by three zero bytes
            if (bytesRead >= 4 && bom[0] != 0 && bom[1] == 0 && bom[2] == 0 && bom[3] == 0) {
                // For UTF-32LE, we've consumed all 4 bytes that define the first character
                // The InputStreamReader will read from the original stream, so we need to
                // push back all bytes so the InputStreamReader can read them with the correct encoding
                pushbackIn.unread(bom, 0, bytesRead);
                return Charset.forName("UTF-32LE");
            }
            // Check for UTF-32BE pattern: three zero bytes followed by non-zero byte
            else if (bytesRead >= 4 && bom[0] == 0 && bom[1] == 0 && bom[2] == 0 && bom[3] != 0) {
                // For UTF-32BE, we've consumed all 4 bytes that define the first character
                // The InputStreamReader will read from the original stream, so we need to
                // push back all bytes so the InputStreamReader can read them with the correct encoding
                pushbackIn.unread(bom, 0, bytesRead);
                return Charset.forName("UTF-32BE");
            }
            // Check for UTF-16LE pattern: non-zero byte followed by zero byte
            else if (bytesRead >= 2 && bom[0] != 0 && bom[1] == 0) {
                // For UTF-16LE, we've consumed 2 bytes that define the first character
                // The InputStreamReader will read from the original stream, so we need to
                // push back all bytes so the InputStreamReader can read them with the correct encoding
                pushbackIn.unread(bom, 0, bytesRead);
                return StandardCharsets.UTF_16LE;
            }
            // Check for UTF-16BE pattern: zero byte followed by non-zero byte
            else if (bytesRead >= 2 && bom[0] == 0 && bom[1] != 0) {
                // For UTF-16BE, we've consumed 2 bytes that define the first character
                // The InputStreamReader will read from the original stream, so we need to
                // push back all bytes so the InputStreamReader can read them with the correct encoding
                pushbackIn.unread(bom, 0, bytesRead);
                return StandardCharsets.UTF_16BE;
            }

            // Check for unknown encoding patterns that should throw exceptions
            // Single NULL byte (0x00) is not a valid BOM and should be treated as unknown encoding
            if (bytesRead == 1 && bom[0] == 0) {
                throw new JsonException("Unknown encoding: single NULL byte is not a valid BOM");
            }

            // Default to UTF-8 for most cases
            pushbackIn.unread(bom, 0, bytesRead);
            return StandardCharsets.UTF_8;
        } else {
            // No bytes read, default to UTF-8
            return StandardCharsets.UTF_8;
        }
    }

    private boolean matches(byte[] array, byte[] pattern, int length) {
        for (int i = 0; i < length; i++) {
            if (array[i] != pattern[i]) {
                return false;
            }
        }
        return true;
    }
}
