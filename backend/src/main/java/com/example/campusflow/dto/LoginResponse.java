package com.example.campusflow.dto;

public record LoginResponse(String token, String type, UserResponse user) {}
