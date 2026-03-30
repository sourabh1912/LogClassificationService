package com.example.logclassifier.model;

import java.util.List;
import java.util.Map;

public record ClassificationSummary(
        String source,
        int totalLines,
        long errorCount,
        long warnCount,
        Map<ErrorCategory, Long> errorCountsByCategory,
        List<ClassifiedLine> errors,
        List<ClassifiedLine> warnings
) {
}
