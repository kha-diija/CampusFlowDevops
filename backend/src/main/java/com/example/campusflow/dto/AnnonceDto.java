package com.example.campusflow.dto;

import com.example.campusflow.enums.CibleAnnonce;
import java.time.LocalDateTime;

public record AnnonceDto(
    Long id,
    String titre,
    String contenu,
    LocalDateTime datePublication,
    LocalDateTime dateExpiration,
    String auteur,
    CibleAnnonce cible
) {
    public AnnonceDto(Long id, String titre, String contenu, LocalDateTime datePublication, String auteur) {
        this(id, titre, contenu, datePublication, null, auteur, CibleAnnonce.TOUS);
    }
}
