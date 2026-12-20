package com.example.campusflow.service;

import com.example.campusflow.dto.AffectationAnnuelleDto;
import com.example.campusflow.dto.AffectationAnnuelleRequest;
import com.example.campusflow.entity.AffectationAnnuelle;
import com.example.campusflow.entity.AnneeUniversitaire;
import com.example.campusflow.entity.ClubAssociation;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.AffectationAnnuelleRepository;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AffectationAnnuelleService {
    private final AffectationAnnuelleRepository repository;
    private final SalleRepository salleRepository;
    private final ClubAssociationRepository clubRepository;
    private final AnneeUniversitaireRepository anneeRepository;
    private final DisponibiliteService disponibiliteService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<AffectationAnnuelleDto> lister() {
        return repository.findAll().stream().map(this::dto).toList();
    }

    @Transactional
    public AffectationAnnuelleDto creer(AffectationAnnuelleRequest request, Utilisateur admin) {
        if (request.dateDebut() == null || request.dateFin() == null || request.dateFin().isBefore(request.dateDebut())
                || request.heureDebut() == null || request.heureFin() == null
                || request.heureDebut().isBefore(LocalTime.of(8, 0))
                || request.heureFin().isAfter(LocalTime.of(18, 0))
                || !request.heureDebut().isBefore(request.heureFin())) {
            throw erreur("Dates et horaires invalides (08:00–18:00).");
        }
        Salle salle = salleRepository.findByIdForUpdate(request.salleId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable."));
        ClubAssociation club = clubRepository.findById(request.clubId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club introuvable."));
        AnneeUniversitaire annee = anneeRepository.findById(request.anneeUniversitaireId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Année universitaire introuvable."));
        if (request.dateDebut().isBefore(annee.getDateDebut()) || request.dateFin().isAfter(annee.getDateFin())) {
            throw erreur("Les dates doivent être comprises dans l'année universitaire.");
        }
        String jour = normaliserJour(request.jourSemaine());
        DayOfWeek weekday = DayOfWeek.valueOf(jour);
        List<String> conflits = new ArrayList<>();
        LocalDate date = request.dateDebut();
        while (!date.isAfter(request.dateFin())) {
            if (date.getDayOfWeek() == weekday) {
                LocalDate occurrenceDate = date;
                disponibiliteService.motifOccupation(salle.getId(), occurrenceDate, request.heureDebut(), request.heureFin())
                        .ifPresent(motif -> conflits.add(occurrenceDate + " : " + motif));
            }
            date = date.plusDays(1);
        }
        if (!conflits.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "L'affectation chevauche des créneaux occupés : " + String.join(" ; ", conflits));

        AffectationAnnuelle affectation = new AffectationAnnuelle();
        affectation.setSalle(salle);
        affectation.setClub(club);
        affectation.setAnneeUniversitaire(annee);
        affectation.setJourSemaine(jour);
        affectation.setDateDebut(request.dateDebut());
        affectation.setDateFin(request.dateFin());
        affectation.setHeureDebut(request.heureDebut());
        affectation.setHeureFin(request.heureFin());
        AffectationAnnuelle saved = repository.save(affectation);
        auditService.enregistrer(admin, "AFFECTATION_ANNUELLE_CREEE:" + saved.getId(), null,
            "SALLE=" + salle.getId() + ";CLUB=" + club.getId());
        return dto(saved);
    }

    @Transactional
    public void supprimer(Long id, Utilisateur admin) {
        AffectationAnnuelle affectation = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Affectation annuelle introuvable."));
        auditService.enregistrer(admin, "AFFECTATION_ANNUELLE_SUPPRIMEE:" + id,
            "SALLE=" + affectation.getSalle().getId() + ";CLUB="
                + affectation.getClub().getId() + ";JOUR=" + affectation.getJourSemaine()
                + ";DEBUT=" + affectation.getDateDebut() + ";FIN=" + affectation.getDateFin(), null);
        repository.delete(affectation);
    }

    private AffectationAnnuelleDto dto(AffectationAnnuelle a) {
        return new AffectationAnnuelleDto(a.getId(), a.getSalle().getId(), a.getSalle().getNom(),
                a.getClub().getId(), a.getClub().getNom(), a.getAnneeUniversitaire().getId(),
                a.getAnneeUniversitaire().getLibelle(), a.getJourSemaine(), a.getDateDebut(), a.getDateFin(),
                a.getHeureDebut(), a.getHeureFin());
    }

    private String normaliserJour(String raw) {
        if (raw == null) throw erreur("Le jour de la semaine est obligatoire.");
        String day = raw.trim().toUpperCase(Locale.ROOT);
        return switch (day) {
            case "LUNDI", "LUN", "MONDAY", "MON" -> "MONDAY";
            case "MARDI", "MAR", "TUESDAY", "TUE" -> "TUESDAY";
            case "MERCREDI", "MER", "WEDNESDAY", "WED" -> "WEDNESDAY";
            case "JEUDI", "JEU", "THURSDAY", "THU" -> "THURSDAY";
            case "VENDREDI", "VEN", "FRIDAY", "FRI" -> "FRIDAY";
            case "SAMEDI", "SAM", "SATURDAY", "SAT" -> "SATURDAY";
            case "DIMANCHE", "DIM", "SUNDAY", "SUN" -> "SUNDAY";
            default -> throw erreur("Jour de la semaine invalide.");
        };
    }

    private ResponseStatusException erreur(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
