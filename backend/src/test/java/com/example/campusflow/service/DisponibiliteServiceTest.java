package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.AnneeUniversitaire;
import com.example.campusflow.entity.CoursProgramme;
import com.example.campusflow.entity.EmploiDuTemps;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.AffectationAnnuelleRepository;
import com.example.campusflow.repository.CoursProgrammeRepository;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DisponibiliteServiceTest {
    @Mock CoursProgrammeRepository cours;
    @Mock AffectationAnnuelleRepository affectations;
    @Mock IncidentRepository incidents;
    @Mock ReservationRepository reservations;
    @InjectMocks DisponibiliteService service;

    private final LocalDate date = LocalDate.now().plusDays(4);

    @Test
    void uneSalleLibreNeRetournePasDeMotif() {
        when(cours.findSchedulesForRoom(5L)).thenReturn(List.of());
        when(affectations.findBySalleId(5L)).thenReturn(List.of());
        when(incidents.existsBySalleIdAndBloquantTrue(5L)).thenReturn(false);
        when(reservations.findBySalleIdAndStatutIn(5L, List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of());
        assertTrue(service.motifOccupation(5L, date, LocalTime.of(10, 0), LocalTime.of(11, 0)).isEmpty());
    }

    @Test
    void unIncidentExplicitementBloquantBloqueLaSalle() {
        when(cours.findSchedulesForRoom(5L)).thenReturn(List.of());
        when(affectations.findBySalleId(5L)).thenReturn(List.of());
        when(incidents.existsBySalleIdAndBloquantTrue(5L)).thenReturn(true);
        Optional<String> reason = service.motifOccupation(5L, date, LocalTime.of(10, 0), LocalTime.of(11, 0));
        assertEquals("La salle reste bloquée par un incident nécessitant une levée administrative.", reason.orElseThrow());
    }

    @Test
    void incidentNonBloquantNeRendPasAutomatiquementLaSalleIndisponible() {
        when(cours.findSchedulesForRoom(5L)).thenReturn(List.of());
        when(affectations.findBySalleId(5L)).thenReturn(List.of());
        when(incidents.existsBySalleIdAndBloquantTrue(5L)).thenReturn(false);
        when(reservations.findBySalleIdAndStatutIn(5L, List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of());
        assertTrue(service.motifOccupation(5L, date, LocalTime.of(10, 0), LocalTime.of(11, 0)).isEmpty());
    }

    @Test
    void unCoursOfficielImporteBloqueUnChevauchementPartiel() {
        AnneeUniversitaire year = new AnneeUniversitaire();
        year.setDateDebut(date.minusMonths(1)); year.setDateFin(date.plusMonths(1));
        EmploiDuTemps schedule = new EmploiDuTemps(); schedule.setAnneeUniversitaire(year);
        CoursProgramme lesson = new CoursProgramme();
        lesson.setJour("LUNDI"); lesson.setHeureDebut(LocalTime.of(10, 30));
        lesson.setHeureFin(LocalTime.of(12, 0)); lesson.setMatiere("Java"); lesson.setEmploiDuTemps(schedule);
        when(cours.findSchedulesForRoom(5L)).thenReturn(List.of(lesson));
        assertEquals("La salle est occupée par un cours officiel sur ce créneau.",
                service.motifOccupation(5L, date.with(java.time.DayOfWeek.MONDAY),
                        LocalTime.of(10, 0), LocalTime.of(11, 0)).orElseThrow());
    }

    @Test
    void reservationQuiChevauchePartiellementBloqueLeCreneau() {
        ReservationPonctuelle reservation = new ReservationPonctuelle();
        reservation.setId(8L);
        reservation.setDate(date);
        reservation.setHeureDebut(LocalTime.of(10, 30));
        reservation.setHeureFin(LocalTime.of(12, 0));
        when(cours.findSchedulesForRoom(5L)).thenReturn(List.of());
        when(affectations.findBySalleId(5L)).thenReturn(List.of());
        when(incidents.existsBySalleIdAndBloquantTrue(5L)).thenReturn(false);
        when(reservations.findBySalleIdAndStatutIn(5L, List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of(reservation));
        assertTrue(service.motifOccupation(5L, date, LocalTime.of(10, 0), LocalTime.of(11, 0)).isPresent());
    }

    @Test
    void rechercherParSalleInclutDemandesEnAttenteEtAcceptations() {
        when(cours.findSchedulesForRoom(5L)).thenReturn(List.of());
        when(affectations.findBySalleId(5L)).thenReturn(List.of());
        when(incidents.existsBySalleIdAndBloquantTrue(5L)).thenReturn(false);
        when(reservations.findBySalleIdAndStatutIn(5L, List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of());
        service.motifOccupation(5L, date, LocalTime.of(10, 0), LocalTime.of(11, 0));
        verify(reservations).findBySalleIdAndStatutIn(5L, List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE));
    }
}
