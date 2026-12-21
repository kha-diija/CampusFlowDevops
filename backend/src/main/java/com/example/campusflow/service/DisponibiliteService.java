package com.example.campusflow.service;

import com.example.campusflow.dto.OccupationDto;
import com.example.campusflow.entity.AffectationAnnuelle;
import com.example.campusflow.entity.CoursProgramme;
import com.example.campusflow.entity.OccurrenceReservation;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.ReservationRecurrente;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.AffectationAnnuelleRepository;
import com.example.campusflow.repository.CoursProgrammeRepository;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DisponibiliteService {

    private static final Collection<StatutReservation> BLOQUANTS = List.of(
            StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE);
    private final CoursProgrammeRepository coursRepository;
    private final AffectationAnnuelleRepository affectationRepository;
    private final IncidentRepository incidentRepository;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public Optional<String> motifOccupation(Long salleId, LocalDate date, LocalTime debut, LocalTime fin) {
        return motifOccupation(salleId, date, debut, fin, null);
    }

    @Transactional(readOnly = true)
    public Optional<String> motifOccupation(Long salleId, LocalDate date, LocalTime debut, LocalTime fin,
                                             Long reservationExclue) {
        return motifOccupation(salleId, date, debut, fin, reservationExclue, true);
    }

    @Transactional(readOnly = true)
    public Optional<String> motifOccupation(Long salleId, LocalDate date, LocalTime debut, LocalTime fin,
                                             Long reservationExclue, boolean demandesEnAttenteBloquantes) {
        for (CoursProgramme cours : coursRepository.findSchedulesForRoom(salleId)) {
            if (coursActifLe(cours, date) && jourCorrespond(cours.getJour(), date.getDayOfWeek())
                    && chevauche(debut, fin, cours.getHeureDebut(), cours.getHeureFin())) {
                return Optional.of("La salle est occupée par un cours officiel sur ce créneau.");
            }
        }
        for (AffectationAnnuelle affectation : affectationRepository.findBySalleId(salleId)) {
            if (!date.isBefore(affectation.getDateDebut()) && !date.isAfter(affectation.getDateFin())
                    && jourCorrespond(affectation.getJourSemaine(), date.getDayOfWeek())
                    && chevauche(debut, fin, affectation.getHeureDebut(), affectation.getHeureFin())) {
                return Optional.of("La salle est affectée à un club sur ce créneau.");
            }
        }
        if (incidentRepository.existsBySalleIdAndBloquantTrue(salleId)) {
            return Optional.of("La salle reste bloquée par un incident nécessitant une levée administrative.");
        }
        Collection<StatutReservation> statuts = demandesEnAttenteBloquantes
            ? BLOQUANTS : List.of(StatutReservation.ACCEPTEE);
        for (Reservation reservation : reservationRepository.findBySalleIdAndStatutIn(salleId, statuts)) {
            if (reservationExclue != null && reservationExclue.equals(reservation.getId())) {
                continue;
            }
            for (Plage plage : plages(reservation, date)) {
                if (chevauche(debut, fin, plage.debut(), plage.fin())) {
                    return Optional.of("Ce créneau chevauche une autre demande ou réservation.");
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Vérifie qu'un créneau hebdomadaire d'emploi du temps (jour + heures) ne chevauche aucune
     * réservation EN_ATTENTE / ACCEPTEE, ni aucune affectation annuelle de club, pour au moins
     * une date de la période [depuis ; jusqu'a]. Retourne la liste des conflits (vide = OK).
     * Seules les dates >= depuis sont contrôlées : le passé est de l'historique.
     */
    @Transactional(readOnly = true)
    public List<String> conflitsCreneauHebdomadaire(Long salleId, String jour, LocalTime debut, LocalTime fin,
                                                     LocalDate depuis, LocalDate jusqua) {
        List<String> conflits = new ArrayList<>();
        for (AffectationAnnuelle affectation : affectationRepository.findBySalleId(salleId)) {
            if (!jourCorrespond(affectation.getJourSemaine(), jourDeSemaine(jour))
                    || !chevauche(debut, fin, affectation.getHeureDebut(), affectation.getHeureFin())) {
                continue;
            }
            LocalDate d = max(depuis, affectation.getDateDebut());
            LocalDate f = jusqua.isBefore(affectation.getDateFin()) ? jusqua : affectation.getDateFin();
            for (LocalDate date = d; !date.isAfter(f); date = date.plusDays(1)) {
                if (date.getDayOfWeek() == jourDeSemaine(jour)) {
                    conflits.add("affectation annuelle d'un club le " + date);
                    break;
                }
            }
        }
        for (Reservation reservation : reservationRepository.findBySalleIdAndStatutIn(salleId, BLOQUANTS)) {
            for (LocalDate date = depuis; !date.isAfter(jusqua); date = date.plusDays(1)) {
                if (date.getDayOfWeek() != jourDeSemaine(jour)) {
                    continue;
                }
                for (Plage plage : plages(reservation, date)) {
                    if (chevauche(debut, fin, plage.debut(), plage.fin())) {
                        conflits.add("réservation #" + reservation.getId() + " ("
                            + (reservation.getStatut() == StatutReservation.ACCEPTEE ? "acceptée" : "en attente")
                            + ") le " + date + " de " + plage.debut() + " à " + plage.fin());
                    }
                }
            }
        }
        return conflits;
    }

    private DayOfWeek jourDeSemaine(String jour) {
        return switch (jour.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "LUNDI" -> DayOfWeek.MONDAY;
            case "MARDI" -> DayOfWeek.TUESDAY;
            case "MERCREDI" -> DayOfWeek.WEDNESDAY;
            case "JEUDI" -> DayOfWeek.THURSDAY;
            case "VENDREDI" -> DayOfWeek.FRIDAY;
            case "SAMEDI" -> DayOfWeek.SATURDAY;
            default -> DayOfWeek.SUNDAY;
        };
    }

    private LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    @Transactional(readOnly = true)
    public List<OccupationDto> occupations(Long salleId, LocalDate date) {
        List<OccupationDto> result = new ArrayList<>();
        for (CoursProgramme cours : coursRepository.findSchedulesForRoom(salleId)) {
            if (coursActifLe(cours, date) && jourCorrespond(cours.getJour(), date.getDayOfWeek())) {
                result.add(new OccupationDto("COURS", date, cours.getHeureDebut(), cours.getHeureFin(), cours.getMatiere()));
            }
        }
        for (AffectationAnnuelle affectation : affectationRepository.findBySalleId(salleId)) {
            if (!date.isBefore(affectation.getDateDebut()) && !date.isAfter(affectation.getDateFin())
                    && jourCorrespond(affectation.getJourSemaine(), date.getDayOfWeek())) {
                result.add(new OccupationDto("INDISPONIBILITE", date, affectation.getHeureDebut(),
                        affectation.getHeureFin(), "Affectation annuelle"));
            }
        }
        for (Reservation reservation : reservationRepository.findBySalleIdAndStatutIn(salleId, BLOQUANTS)) {
            for (Plage plage : plages(reservation, date)) {
                result.add(new OccupationDto("RESERVATION", date, plage.debut(), plage.fin(), "Réservée"));
            }
        }
        if (incidentRepository.existsBySalleIdAndBloquantTrue(salleId)) {
            result.add(new OccupationDto("INCIDENT", date, LocalTime.MIN, LocalTime.MAX,
                "Salle bloquée par un incident — levée administrative requise"));
        }
        result.sort(Comparator.comparing(OccupationDto::heureDebut));
        return result;
    }

    @Transactional(readOnly = true)
    public boolean salleBloqueeParIncident(Long salleId) {
        return incidentRepository.existsBySalleIdAndBloquantTrue(salleId);
    }

    private boolean coursActifLe(CoursProgramme cours, LocalDate date) {
        LocalDate debut = cours.getEmploiDuTemps().getAnneeUniversitaire().getDateDebut();
        LocalDate fin = cours.getEmploiDuTemps().getAnneeUniversitaire().getDateFin();
        return (debut == null || !date.isBefore(debut)) && (fin == null || !date.isAfter(fin));
    }

    private List<Plage> plages(Reservation reservation, LocalDate date) {
        List<Plage> result = new ArrayList<>();
        if (reservation instanceof ReservationPonctuelle ponctuelle && date.equals(ponctuelle.getDate())) {
            result.add(new Plage(ponctuelle.getHeureDebut(), ponctuelle.getHeureFin()));
        } else if (reservation instanceof ReservationRecurrente recurrente) {
            for (OccurrenceReservation occurrence : recurrente.getOccurrences()) {
                if (date.equals(occurrence.getDate()) && occurrence.getStatut() != StatutReservation.ANNULEE
                    && occurrence.getStatut() != StatutReservation.REFUSEE) {
                    result.add(new Plage(occurrence.getHeureDebut(), occurrence.getHeureFin()));
                }
            }
        }
        return result;
    }

    private boolean chevauche(LocalTime debutA, LocalTime finA, LocalTime debutB, LocalTime finB) {
        return debutA.isBefore(finB) && finA.isAfter(debutB);
    }

    private boolean jourCorrespond(String jour, DayOfWeek day) {
        if (jour == null) return false;
        String normalise = jour.trim().toUpperCase(java.util.Locale.ROOT);
        String francais = switch (day) {
            case MONDAY -> "LUNDI"; case TUESDAY -> "MARDI"; case WEDNESDAY -> "MERCREDI";
            case THURSDAY -> "JEUDI"; case FRIDAY -> "VENDREDI"; case SATURDAY -> "SAMEDI"; case SUNDAY -> "DIMANCHE";
        };
        return normalise.equals(francais) || normalise.equals(day.name())
                || normalise.equals(francais.substring(0, 3)) || normalise.equals(day.name().substring(0, 3));
    }

    private record Plage(LocalTime debut, LocalTime fin) { }
}
