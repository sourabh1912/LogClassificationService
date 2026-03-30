package com.example.logclassifier.model;

/**
 * @param errorCategory only set when {@code level == LogLevel.ERROR}; otherwise {@code null}
 */
public record ClassifiedLine(int lineNumber, LogLevel level, ErrorCategory errorCategory, String rawLine) {
}
