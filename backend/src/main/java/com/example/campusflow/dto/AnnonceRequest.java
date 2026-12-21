package com.example.campusflow.dto;

import com.example.campusflow.enums.CibleAnnonce;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record AnnonceRequest(
    @NotBlank @Size(max = 255) String titre,
    @NotBlank @Size(max = 5000) String contenu,
    LocalDateTime datePublication,
    LocalDateTime dateExpiration,
    CibleAnnonce cible
) {}
