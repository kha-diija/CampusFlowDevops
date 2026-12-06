package com.example.campusflow.dto;

import java.util.List;

public record CsvValidationReport(
    int totalLines,
    int validLines,
    int invalidLines,
    int conflictCount,
    List<CsvValidationError> errors,
    List<CoursCsvPreview> preview
) {}
