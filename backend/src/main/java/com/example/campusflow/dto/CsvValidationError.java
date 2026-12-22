package com.example.campusflow.dto;

public record CsvValidationError(
    int line,
    String column,
    String value,
    String message
) {}
