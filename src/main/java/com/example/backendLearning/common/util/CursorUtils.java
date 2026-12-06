package com.example.backendLearning.common.util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class CursorUtils {

    private CursorUtils() {
    }

    public static String encode(Long id) {
        if (id == null) {
            return null;
        }
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(String.valueOf(id).getBytes(StandardCharsets.UTF_8));
    }

    public static Long decode(String cursor) {
        if (cursor == null || cursor.trim().isEmpty()) {
            return null;
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(cursor.trim());
            return Long.parseLong(new String(decoded, StandardCharsets.UTF_8));
        } catch (Exception e) {
            // If already a plain number, fallback to parse directly
            try {
                return Long.parseLong(cursor.trim());
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
