package com.hospital.common;

import java.util.Map;

/** The body of every error response. fieldErrors maps a form field to its message. */
public record ApiError(String message, Map<String, String> fieldErrors) {

    public ApiError(String message) {
        this(message, Map.of());
    }
}
