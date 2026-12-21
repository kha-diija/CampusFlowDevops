package com.example.campusflow.dto;

import java.time.LocalDateTime;

public record NotificationDto(
    Long id,
    String titre,
    String contenu,
    String type,
    String referenceType,
    Long referenceId,
    LocalDateTime dateEnvoi,
    Boolean lu
) {}
