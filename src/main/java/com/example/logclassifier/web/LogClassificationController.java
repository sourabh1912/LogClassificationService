package com.example.logclassifier.web;

import com.example.logclassifier.model.ClassificationSummary;
import com.example.logclassifier.service.LogClassificationService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/logs")
public class LogClassificationController {

    private final LogClassificationService logClassificationService;

    public LogClassificationController(LogClassificationService logClassificationService) {
        this.logClassificationService = logClassificationService;
    }

    @GetMapping(value = "/classify", produces = MediaType.APPLICATION_JSON_VALUE)
    public ClassificationSummary classify() throws IOException {
        return logClassificationService.classifyConfiguredLog();
    }
}
