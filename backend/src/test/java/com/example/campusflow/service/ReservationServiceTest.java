package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.AnnulationReservationRequest;
import com.example.campusflow.dto.ReservationRequest;
import com.example.campusflow.entity.AnneeUniversitaire;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Historique;
import com.example.campusflow.entity.OccurrenceReservation;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.ReservationRecurrente;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.enums.TypeActivite;
import com.example.campusflow.enums.TypeReservation;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.EquipementRepository;
import com.example.campusflow.repository.EtudiantRepository;
import com.example.campusflow.repository.HistoriqueRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {
    @Mock ReservationRepository reservationRepository;
    @Mock SalleRepository salleRepository;
    @Mock EquipementRepository equipementRepository;
    @Mock ClasseRepository classeRepository;
    @Mock ClubAssociationRepository clubRepository;
    @Mock AnneeUniversitaireRepository anneeRepository;
    @Mock HistoriqueRepository historiqueRepository;
    @Mock DisponibiliteService disponibiliteService;
    @Mock NotificationService notificationService;
    @Mock EtudiantRepository etudiantRepository;
    @InjectMocks ReservationService service;

    private Etudiant etudiant;
    private Salle salle;

    @BeforeEach
    void setUp() {
        etudiant = new Etudiant();
        etudiant.setId(42L);
        etudiant.setRole(Role.ETUDIANT);
        etudiant.setResponsableClasse(true); // responsable de classe : pas d'obligation de club
        salle = new Salle();
        salle.setId(7L);
        salle.setNom("Salle A");
        salle.setCapacite(30);
        salle.setDisponible(true);
        salle.setEquipementListe(new ArrayList<>());
    }

    @Test
    void rejetteUneDemandeMoinsDe48HeuresAvantLeDebut() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.creer(request(LocalDate.now().plusDays(1), "10:00", "11:00", 10), etudiant));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository);
    }

    @Test
    void rejetteLesHorairesHorsDesBornesEtLesIntervallesInvalides() {
        for (String[] times : List.of(new String[]{"07:59", "09:00"}, new String[]{"17:00", "18:01"},
                new String[]{"10:00", "10:00"}, new String[]{"11:00", "10:00"})) {
            ResponseStatusException error = assertThrows(ResponseStatusException.class,
                    () -> service.creer(request(LocalDate.now().plusDays(5), times[0], times[1], 10), etudiant));
            assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        }
        verifyNoInteractions(salleRepository);
    }

    @Test
    void rejetteUneCapaciteDepassee() {
        when(salleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(salle));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.creer(request(LocalDate.now().plusDays(5), "10:00", "11:00", 31), etudiant));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void verifieLaSalleEtLEquipementAvantLaCreation() {
        when(salleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(salle));
        ReservationRequest request = new ReservationRequest(7L, TypeReservation.PONCTUELLE,
                LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(11, 0),
                null, null, null, List.of(), null, 10, "Réunion", TypeActivite.REUNION,
                List.of(80L), List.of(), null);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.creer(request, etudiant));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void refuseLesConflitsEtConserveLaDateDansLeMessage() {
        when(salleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(salle));
        LocalDate date = LocalDate.now().plusDays(5);
        when(disponibiliteService.motifOccupation(7L, date, LocalTime.of(10, 0), LocalTime.of(11, 0)))
                .thenReturn(Optional.of("Cours officiel"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.creer(request(date, "10:00", "11:00", 10), etudiant));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        org.junit.jupiter.api.Assertions.assertTrue(error.getReason().contains(date.toString()));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void enregistreUneDemandePonctuelleEnAttenteEtAvecLesDonneesNettoyees() {
        when(salleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(salle));
        when(disponibiliteService.motifOccupation(any(), any(), any(), any())).thenReturn(Optional.empty());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation saved = invocation.getArgument(0);
            saved.setId(12L);
            return saved;
        });
        LocalDate date = LocalDate.now().plusDays(5);
        ReservationRequest request = request(date, "10:00", "11:00", 12);
        request.setMotif("  Réunion projet  ");

        service.creer(request, etudiant);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        ReservationPonctuelle saved = (ReservationPonctuelle) captor.getValue();
        assertEquals(StatutReservation.EN_ATTENTE, saved.getStatut());
        assertEquals("Réunion projet", saved.getMotif());
        assertEquals(date, saved.getDate());
        assertEquals(etudiant, saved.getUtilisateur());
        verify(salleRepository).findByIdForUpdate(7L);
    }

    @Test
    void verifieChaqueOccurrenceRecurrenteEtAgregeToutesLesDatesEnConflit() {
        LocalDate start = LocalDate.now().plusDays(8);
        while (start.getDayOfWeek().getValue() != 1) start = start.plusDays(1);
        LocalDate end = start.plusDays(14);
        AnneeUniversitaire year = new AnneeUniversitaire();
        year.setId(3L);
        year.setDateDebut(start.minusDays(30));
        year.setDateFin(end.plusDays(30));
        when(salleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(salle));
        when(anneeRepository.findById(3L)).thenReturn(Optional.of(year));
        when(disponibiliteService.motifOccupation(eq(7L), any(), any(), any()))
                .thenReturn(Optional.empty(), Optional.of("Cours"), Optional.empty());
        ReservationRequest request = new ReservationRequest(7L, TypeReservation.RECURRENTE, null,
                LocalTime.of(10, 0), LocalTime.of(11, 0), start, end, "HEBDOMADAIRE",
                List.of("MONDAY"), 3L, 10, "Réunion récurrente", TypeActivite.REUNION,
                List.of(), List.of(), null);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.creer(request, etudiant));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        org.junit.jupiter.api.Assertions.assertTrue(error.getReason().contains(start.plusDays(7).toString()));
        verify(disponibiliteService, org.mockito.Mockito.times(3)).motifOccupation(eq(7L), any(), any(), any());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void unEtudiantNePeutPasConsulterUneReservationAutre() {
        Etudiant other = new Etudiant(); other.setId(43L); other.setRole(Role.ETUDIANT);
        ReservationPonctuelle reservation = new ReservationPonctuelle();
        reservation.setId(12L); reservation.setUtilisateur(etudiant);
        when(reservationRepository.findById(12L)).thenReturn(Optional.of(reservation));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.detail(12L, other, false));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void unRefusSansMotifEstRejeteEtUnNonAdminNePeutPasPrendreUneDecision() {
        Administrateur admin = new Administrateur();
        admin.setId(1L);
        admin.setRole(Role.ADMIN);
        ResponseStatusException missingReason = assertThrows(ResponseStatusException.class,
                () -> service.refuser(12L, "  ", admin));
        assertEquals(HttpStatus.BAD_REQUEST, missingReason.getStatusCode());

        ResponseStatusException forbidden = assertThrows(ResponseStatusException.class,
                () -> service.accepter(12L, etudiant));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void unEnseignantNePeutPasCreerUneReservationRecurrente() {
        Enseignant professeur = new Enseignant();
        professeur.setId(77L);
        professeur.setRole(Role.PROF);
        ReservationRequest request = new ReservationRequest(7L, TypeReservation.RECURRENTE, null,
                LocalTime.of(10, 0), LocalTime.of(11, 0), LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(30), "HEBDOMADAIRE", List.of("MONDAY"), 3L, 10,
                "Récurrence interdite", TypeActivite.REUNION_PEDAGOGIQUE, List.of(), List.of(), null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.creer(request, professeur));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository);
    }

    @Test
    void unExamenSansClasseEstRefusePourUnEnseignant() {
        Enseignant professeur = new Enseignant();
        professeur.setId(77L);
        professeur.setRole(Role.PROF);
        ReservationRequest request = new ReservationRequest(7L, TypeReservation.PONCTUELLE,
                LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(11, 0),
                null, null, null, List.of(), null, 10, "Examen", TypeActivite.EXAMEN,
                List.of(), List.of(), null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.creer(request, professeur));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository);
    }

    @Test
    void unEtudiantNePeutPasDemanderUnExamen() {
        ReservationRequest request = new ReservationRequest(7L, TypeReservation.PONCTUELLE,
                LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(11, 0),
                null, null, null, List.of(), null, 10, "Examen", TypeActivite.EXAMEN,
                List.of(), List.of(), null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.creer(request, etudiant));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository);
    }

    @Test
    void annulerUneOccurrenceEnAttenteNeModifiePasLesAutres() {
        ReservationRecurrente reservation = new ReservationRecurrente();
        reservation.setId(100L);
        reservation.setUtilisateur(etudiant);
        reservation.setSalle(salle);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        OccurrenceReservation first = occurrence(1L, LocalDate.now().plusDays(5), StatutReservation.EN_ATTENTE);
        OccurrenceReservation second = occurrence(2L, LocalDate.now().plusDays(12), StatutReservation.EN_ATTENTE);
        reservation.getOccurrences().add(first);
        reservation.getOccurrences().add(second);
        when(reservationRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(reservation));
        when(historiqueRepository.save(any(Historique.class))).thenAnswer(invocation -> {
            Historique historique = invocation.getArgument(0);
            historique.setId(50L);
            return historique;
        });

        service.annulerOuDemanderAnnulation(100L, etudiant, new AnnulationReservationRequest(1L, "UNIQUE"));

        assertEquals(StatutReservation.ANNULEE, first.getStatut());
        assertEquals(StatutReservation.EN_ATTENTE, second.getStatut());
        assertEquals(StatutReservation.EN_ATTENTE, reservation.getStatut());
    }

    @Test
    void accepterUneRecurrenceNeReactivePasUneOccurrenceDejaAnnulee() {
        ReservationRecurrente reservation = new ReservationRecurrente();
        reservation.setId(100L);
        reservation.setUtilisateur(etudiant);
        reservation.setSalle(salle);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setTypeActivite(TypeActivite.REUNION);
        OccurrenceReservation first = occurrence(1L, LocalDate.now().plusDays(5), StatutReservation.ANNULEE);
        OccurrenceReservation second = occurrence(2L, LocalDate.now().plusDays(12), StatutReservation.EN_ATTENTE);
        reservation.getOccurrences().add(first);
        reservation.getOccurrences().add(second);
        when(reservationRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(reservation));
        when(salleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(salle));
        when(disponibiliteService.motifOccupation(eq(7L), any(), any(), any(), eq(100L), eq(false)))
                .thenReturn(Optional.empty());
        Administrateur admin = new Administrateur();
        admin.setId(1L);
        admin.setRole(Role.ADMIN);

        service.accepter(100L, admin);

        assertEquals(StatutReservation.ANNULEE, first.getStatut());
        assertEquals(StatutReservation.ACCEPTEE, second.getStatut());
        assertEquals(StatutReservation.ACCEPTEE, reservation.getStatut());
    }

    private OccurrenceReservation occurrence(Long id, LocalDate date, StatutReservation statut) {
        OccurrenceReservation occurrence = new OccurrenceReservation();
        occurrence.setId(id);
        occurrence.setDate(date);
        occurrence.setHeureDebut(LocalTime.of(10, 0));
        occurrence.setHeureFin(LocalTime.of(11, 0));
        occurrence.setStatut(statut);
        return occurrence;
    }

    private ReservationRequest request(LocalDate date, String start, String end, int participants) {
        return new ReservationRequest(7L, TypeReservation.PONCTUELLE, date,
                LocalTime.parse(start), LocalTime.parse(end), null, null, null, List.of(), null,
                participants, "Réunion", TypeActivite.REUNION, List.of(), List.of(), null);
    }
}
