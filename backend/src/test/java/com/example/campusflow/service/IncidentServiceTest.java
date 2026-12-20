package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.IncidentDto;
import com.example.campusflow.dto.IncidentRequest;
import com.example.campusflow.dto.IncidentStatusRequest;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Incident;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutIncident;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.HistoriqueRepository;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {
    @Mock IncidentRepository incidentRepository;
    @Mock SalleRepository salleRepository;
    @Mock ReservationRepository reservationRepository;
    @Mock HistoriqueRepository historiqueRepository;
    @Mock NotificationService notificationService;
    @InjectMocks IncidentService service;

    private Etudiant reporter;
    private Administrateur admin;
    private Salle room;

    @BeforeEach
    void setup() {
        reporter = new Etudiant(); reporter.setId(11L); reporter.setRole(Role.ETUDIANT);
        reporter.setNom("Etudiant"); reporter.setPrenom("Test");
        admin = new Administrateur(); admin.setId(2L); admin.setRole(Role.ADMIN);
        admin.setNom("Admin"); admin.setPrenom("Test");
        room = new Salle(); room.setId(4L); room.setNom("A-101"); room.setDisponible(true);
    }

    @Test
    void utilisateurAuthentifieSignaleIncidentNouveauAvecDateGenereeEtHistorique() {
        when(salleRepository.findById(4L)).thenReturn(Optional.of(room));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(invocation -> {
            Incident incident = invocation.getArgument(0); incident.setId(91L); return incident;
        });

        IncidentDto created = service.signaler(new IncidentRequest(4L, "  Une fenêtre est cassée  "), reporter);

        assertEquals(91L, created.id());
        assertEquals("Une fenêtre est cassée", created.description());
        assertEquals(StatutIncident.NOUVEAU, created.statut());
        assertFalse(created.bloquant());
        assertEquals(reporter.getId(), created.utilisateurId());
        assertTrue(created.dateSignalement().isBefore(LocalDateTime.now().plusSeconds(1)));
        verify(historiqueRepository).save(any());
    }

    @Test
    void descriptionVideEstRejetee() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.signaler(new IncidentRequest(4L, "  "), reporter));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void salleInexistanteEstRejetee() {
        when(salleRepository.findById(4L)).thenReturn(Optional.empty());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.signaler(new IncidentRequest(4L, "Porte endommagée"), reporter));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void utilisateurNePeutPasConsulterIncidentDUnAutre() {
        Incident incident = incident(3L, StatutIncident.NOUVEAU, false);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        Etudiant other = new Etudiant(); other.setId(12L); other.setRole(Role.ETUDIANT);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.detail(3L, other, false));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void nonAdminNePeutPasModifierUnStatut() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.changerStatut(3L, new IncidentStatusRequest(StatutIncident.EN_COURS, true), reporter));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(incidentRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void adminPeutPasserNouveauEnCoursEtRendreIncidentBloquant() {
        Incident incident = incident(3L, StatutIncident.NOUVEAU, false);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(salleRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(incidentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(incident));
        when(reservationRepository.findBySalleIdAndStatutIn(room.getId(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of());

        IncidentDto result = service.changerStatut(3L, new IncidentStatusRequest(StatutIncident.EN_COURS, true), admin);

        assertEquals(StatutIncident.EN_COURS, result.statut());
        assertTrue(result.bloquant());
        verify(historiqueRepository).save(any());
        verify(reservationRepository, times(2)).findBySalleIdAndStatutIn(room.getId(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE));
    }

    @Test
    void resolutionNeLevePasAutomatiquementLeBlocage() {
        Incident incident = incident(3L, StatutIncident.EN_COURS, true);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(salleRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(incidentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(incident));
        when(reservationRepository.findBySalleIdAndStatutIn(room.getId(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of());

        IncidentDto result = service.changerStatut(3L, new IncidentStatusRequest(StatutIncident.RESOLU, null), admin);

        assertEquals(StatutIncident.RESOLU, result.statut());
        assertTrue(result.bloquant(), "Le blocage doit rester jusqu'à l'action explicite de levée.");
    }

    @Test
    void leStatutResoluNePeutPasLeverLeBlocageDansLaMemeOperation() {
        Incident incident = incident(3L, StatutIncident.EN_COURS, true);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(salleRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(incidentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(incident));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.changerStatut(3L, new IncidentStatusRequest(StatutIncident.RESOLU, false), admin));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(incident.getBloquant());
    }

    @Test
    void incidentDejaResoluNePeutPasPerdreSonBlocageViaEndpointStatut() {
        Incident incident = incident(3L, StatutIncident.RESOLU, true);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(salleRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(incidentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(incident));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.changerStatut(3L, new IncidentStatusRequest(StatutIncident.RESOLU, false), admin));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(incident.getBloquant());
    }

    @Test
    void unDeuxiemeIncidentBloquantEmpecheLaLeveeDuPremier() {
        Incident incident = incident(3L, StatutIncident.RESOLU, true);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(salleRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(incidentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(incident));
        when(incidentRepository.existsBySalleIdAndBloquantTrueAndIdNot(room.getId(), 3L)).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.leverBlocage(3L, admin));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(incident.getBloquant());
    }

    @Test
    void blocageEstLeveSeulementApresResolutionEtSansAutreIncidentBloquant() {
        Incident incident = incident(3L, StatutIncident.RESOLU, true);
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(salleRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(incidentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(incident));
        when(incidentRepository.existsBySalleIdAndBloquantTrueAndIdNot(room.getId(), 3L)).thenReturn(false);
        when(reservationRepository.findBySalleIdAndStatutIn(room.getId(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of());

        IncidentDto result = service.leverBlocage(3L, admin);

        assertFalse(result.bloquant());
        verify(historiqueRepository).save(any());
    }

    @Test
    void reserverAvecIncidentsNeSupprimeJamaisLesReservationsEtListeLeursImpacts() {
        Incident incident = incident(3L, StatutIncident.EN_COURS, true);
        Reservation reservation = new ReservationPonctuelleStub();
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));
        when(reservationRepository.findBySalleIdAndStatutIn(room.getId(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE))).thenReturn(List.of(reservation));

        IncidentDto detail = service.detail(3L, admin, true);

        assertEquals(1, detail.reservationsAssociees().size());
        assertEquals(StatutReservation.ACCEPTEE, detail.reservationsAssociees().getFirst().statut());
        verify(reservationRepository, never()).delete(any(Reservation.class));
    }

    private Incident incident(Long id, StatutIncident status, boolean blocking) {
        Incident incident = new Incident(); incident.setId(id); incident.setDescription("Incident test");
        incident.setDateSignalement(LocalDateTime.now()); incident.setStatut(status); incident.setBloquant(blocking);
        incident.setSalle(room); incident.setUtilisateur(reporter);
        return incident;
    }

    private static class ReservationPonctuelleStub extends com.example.campusflow.entity.ReservationPonctuelle {
        ReservationPonctuelleStub() {
            setId(22L);
            setStatut(StatutReservation.ACCEPTEE);
            Etudiant owner = new Etudiant(); owner.setId(21L); owner.setNom("Demandeur"); owner.setPrenom("Réservation");
            setUtilisateur(owner);
        }
    }
}
