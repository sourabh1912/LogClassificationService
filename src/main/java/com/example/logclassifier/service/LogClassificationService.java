package com.example.logclassifier.service;

import com.example.logclassifier.model.ClassificationSummary;
import com.example.logclassifier.model.ClassifiedLine;
import com.example.logclassifier.model.ErrorCategory;
import com.example.logclassifier.model.LogLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class LogClassificationService {

    private record CategoryRule(ErrorCategory category, Pattern pattern) {
    }

    /**
     * First matching rule wins. Order matters: domain-specific before generic (e.g. payment gateway
     * timeouts before generic "timeout" → {@link ErrorCategory#NETWORK}).
     */
    private static final List<CategoryRule> ERROR_CATEGORY_RULES = List.of(
            new CategoryRule(ErrorCategory.PAYMENT, Pattern.compile(
                    "(?i)(payment\\s+gateway|\\bpayment\\b.*\\b(?:fail|error|declin(?:e|ed)?)|\\bstripe\\b|\\bpaypal\\b|billing.*(?:fail|error)|idempotency.*conflict)")),
            new CategoryRule(ErrorCategory.DATABASE, Pattern.compile(
                    "(?i)\\b(?:jdbc|sql(?:exception|state)?|deadlock|connection\\s+pool\\s+exhausted|query\\s+timeout|constraint\\s+violation|postgres|mysql|ora-\\d)")),
            new CategoryRule(ErrorCategory.AUTHENTICATION, Pattern.compile(
                    "(?i)\\b(?:401|403)\\b|unauthori[sz]ed|forbidden|invalid\\s+(?:jwt|token|credential)|authentication\\s+failed|session\\s+expired")),
            new CategoryRule(ErrorCategory.VALIDATION, Pattern.compile(
                    "(?i)validation\\s+failed|invalid\\s+(?:input|payload)|bad\\s+request|constraint\\s+violation\\s*\\(|method\\s+argument\\s+not\\s+valid")),
            new CategoryRule(ErrorCategory.NETWORK, Pattern.compile(
                    "(?i)sockettimeout|connect\\s+timed\\s+out|connection\\s+refused|unknown\\s+host|network\\s+unreachable|ssl|tls|broken\\s+pipe|dns")),
            new CategoryRule(ErrorCategory.APPLICATION, Pattern.compile(
                    "(?i)(?:java\\.lang\\.|javax\\.|jakarta\\.)|nullpointer|illegal(?:state|argument)exception|assertionfailed|caused\\s+by:"))
    );

    /**
     * Typical log tokens: ERROR, WARN / WARNING (case-insensitive, word boundaries).
     */
    private static final Pattern ERROR_PATTERN = Pattern.compile("(?i)\\bERROR\\b");
    private static final Pattern WARN_PATTERN = Pattern.compile("(?i)\\bWARN(?:ING)?\\b");
    private static final Pattern INFO_PATTERN = Pattern.compile("(?i)\\bINFO\\b");
    private static final Pattern DEBUG_PATTERN = Pattern.compile("(?i)\\bDEBUG\\b");
    private static final Pattern TRACE_PATTERN = Pattern.compile("(?i)\\bTRACE\\b");

    private final Resource logResource;

    public LogClassificationService(@Value("${log.classifier.resource}") Resource logResource) {
        this.logResource = logResource;
    }

    public LogLevel classifyLine(String line) {
        if (line == null || line.isBlank()) {
            return LogLevel.UNKNOWN;
        }
        if (ERROR_PATTERN.matcher(line).find()) {
            return LogLevel.ERROR;
        }
        if (WARN_PATTERN.matcher(line).find()) {
            return LogLevel.WARN;
        }
        if (INFO_PATTERN.matcher(line).find()) {
            return LogLevel.INFO;
        }
        if (DEBUG_PATTERN.matcher(line).find()) {
            return LogLevel.DEBUG;
        }
        if (TRACE_PATTERN.matcher(line).find()) {
            return LogLevel.TRACE;
        }
        return LogLevel.UNKNOWN;
    }

    /**
     * Assigns an {@link ErrorCategory} to a single log line. Intended for lines already classified as
     * {@link LogLevel#ERROR}.
     */
    public ErrorCategory categorizeErrorLine(String line) {
        if (line == null || line.isBlank()) {
            return ErrorCategory.UNKNOWN;
        }
        for (CategoryRule rule : ERROR_CATEGORY_RULES) {
            if (rule.pattern().matcher(line).find()) {
                return rule.category();
            }
        }
        return ErrorCategory.UNKNOWN;
    }

    private static Map<ErrorCategory, Long> newEmptyCategoryCounts() {
        EnumMap<ErrorCategory, Long> map = new EnumMap<>(ErrorCategory.class);
        for (ErrorCategory c : ErrorCategory.values()) {
            map.put(c, 0L);
        }
        return map;
    }

    public ClassificationSummary classifyConfiguredLog() throws IOException {
        String source = logResource.getDescription();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(logResource.getInputStream(), StandardCharsets.UTF_8))) {
            return classifyStream(reader, source);
        }
    }

    public ClassificationSummary classifyStream(BufferedReader reader, String source) throws IOException {
        List<ClassifiedLine> errors = new ArrayList<>();
        List<ClassifiedLine> warnings = new ArrayList<>();
        Map<ErrorCategory, Long> errorCountsByCategory = newEmptyCategoryCounts();
        String line;
        int lineNumber = 0;
        int total = 0;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            total++;
            LogLevel level = classifyLine(line);
            ErrorCategory category = null;
            if (level == LogLevel.ERROR) {
                category = categorizeErrorLine(line);
                errorCountsByCategory.merge(category, 1L, Long::sum);
            }
            ClassifiedLine classified = new ClassifiedLine(lineNumber, level, category, line);
            if (level == LogLevel.ERROR) {
                errors.add(classified);
            } else if (level == LogLevel.WARN) {
                warnings.add(classified);
            }
        }
        return new ClassificationSummary(
                source,
                total,
                errors.size(),
                warnings.size(),
                Map.copyOf(errorCountsByCategory),
                List.copyOf(errors),
                List.copyOf(warnings)
        );
    }
}
