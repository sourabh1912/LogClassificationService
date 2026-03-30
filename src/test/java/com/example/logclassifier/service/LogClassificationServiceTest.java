package com.example.logclassifier.service;

import com.example.logclassifier.model.ClassificationSummary;
import com.example.logclassifier.model.ErrorCategory;
import com.example.logclassifier.model.LogLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogClassificationServiceTest {

    private LogClassificationService service;

    @BeforeEach
    void setUp() {
        service = new LogClassificationService(
                new org.springframework.core.io.ClassPathResource("logs/sample.log"));
    }

    @Test
    void classifiesErrorAndWarnByRegex() {
        assertEquals(LogLevel.ERROR, service.classifyLine("2025-01-01 ERROR main - boom"));
        assertEquals(LogLevel.WARN, service.classifyLine("WARN  myapp - low disk"));
        assertEquals(LogLevel.WARN, service.classifyLine("WARNING legacy - deprecated"));
        assertEquals(LogLevel.INFO, service.classifyLine("INFO  boot - started"));
        assertEquals(LogLevel.UNKNOWN, service.classifyLine("random text without level"));
    }

    @Test
    void categorizesErrorLines() {
        String payment = "ERROR pay - Payment gateway timeout after 30s";
        assertEquals(ErrorCategory.PAYMENT, service.categorizeErrorLine(payment));

        assertEquals(ErrorCategory.NETWORK, service.categorizeErrorLine(
                "ERROR net - java.net.SocketTimeoutException: Read timed out"));
        assertEquals(ErrorCategory.DATABASE, service.categorizeErrorLine(
                "ERROR db - SQLException: connection pool exhausted"));
        assertEquals(ErrorCategory.AUTHENTICATION, service.categorizeErrorLine(
                "ERROR auth - 401 Unauthorized: invalid JWT"));
        assertEquals(ErrorCategory.VALIDATION, service.categorizeErrorLine(
                "ERROR api - Validation failed: invalid payload for field x"));
        assertEquals(ErrorCategory.APPLICATION, service.categorizeErrorLine(
                "ERROR svc - NullPointerException in template"));
        assertEquals(ErrorCategory.UNKNOWN, service.categorizeErrorLine(
                "ERROR misc - Something went wrong with vendor code 0xDEAD"));
    }

    @Test
    void sampleLogAggregatesLevelsAndErrorCategories() throws IOException {
        ClassificationSummary summary = service.classifyConfiguredLog();
        assertEquals(23, summary.totalLines());
        assertEquals(10, summary.errorCount());
        assertEquals(4, summary.warnCount());

        var byCat = summary.errorCountsByCategory();
        assertEquals(2, byCat.get(ErrorCategory.PAYMENT));
        assertEquals(2, byCat.get(ErrorCategory.DATABASE));
        assertEquals(1, byCat.get(ErrorCategory.AUTHENTICATION));
        assertEquals(1, byCat.get(ErrorCategory.VALIDATION));
        assertEquals(2, byCat.get(ErrorCategory.NETWORK));
        assertEquals(1, byCat.get(ErrorCategory.APPLICATION));
        assertEquals(1, byCat.get(ErrorCategory.UNKNOWN));
    }
}
