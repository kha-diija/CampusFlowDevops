package com.example.campusflow.controller;

import com.example.campusflow.dto.AuditEntryDto;
import com.example.campusflow.entity.Historique;
import com.example.campusflow.repository.HistoriqueRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/historique")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

    private static final List<String> CATEGORIES = List.of(
        "AFFECTATION_ANNUELLE", "EMPLOI_DU_TEMPS", "RESERVATION", "INCIDENT",
        "UTILISATEUR", "SALLE", "ANNONCE", "PROFIL");

    private final HistoriqueRepository historiqueRepository;

    @GetMapping
    @Transactional(readOnly = true)
    public List<AuditEntryDto> lister(
        @RequestParam(required = false) String categorie,
        @RequestParam(required = false) Long utilisateurId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
        @RequestParam(required = false) String recherche
    ) {
        LocalDateTime from = du == null ? null : du.atStartOfDay();
        LocalDateTime to = au == null ? null : au.plusDays(1).atStartOfDay();
        String needle = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        String requestedCategory = categorie == null ? "" : categorie.trim().toUpperCase(Locale.ROOT);

        return historiqueRepository.findAll(Sort.by(Sort.Direction.DESC, "dateAction")).stream()
            .filter(item -> requestedCategory.isEmpty() || requestedCategory.equals(categorie(item.getAction())))
            .filter(item -> utilisateurId == null || item.getUtilisateur().getId().equals(utilisateurId))
            .filter(item -> from == null || !item.getDateAction().isBefore(from))
            .filter(item -> to == null || item.getDateAction().isBefore(to))
            .filter(item -> needle.isEmpty() || contains(item.getAction(), needle)
                || contains(item.getAncienneValeur(), needle) || contains(item.getNouvelleValeur(), needle)
                || contains(item.getUtilisateur().getEmail(), needle)
                || contains(item.getUtilisateur().getPrenom() + " " + item.getUtilisateur().getNom(), needle))
            .map(this::toDto)
            .toList();
    }

    private AuditEntryDto toDto(Historique item) {
        return new AuditEntryDto(
            item.getId(), categorie(item.getAction()), item.getAction(), item.getAncienneValeur(),
            item.getNouvelleValeur(), item.getDateAction(), item.getUtilisateur().getId(),
            item.getUtilisateur().getPrenom() + " " + item.getUtilisateur().getNom(),
            item.getUtilisateur().getEmail());
    }

    private String categorie(String action) {
        if (action == null) {
            return "AUTRE";
        }
        for (String candidate : CATEGORIES) {
            if (action.startsWith(candidate)) {
                return candidate;
            }
        }
        return "AUTRE";
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
