package com.example.campusflow.service;

import com.example.campusflow.dto.NotificationDto;

/** Publié quand une notification est enregistrée ; poussé en temps réel après le commit. */
public record NotificationCreatedEvent(Long utilisateurId, NotificationDto notification) {}
