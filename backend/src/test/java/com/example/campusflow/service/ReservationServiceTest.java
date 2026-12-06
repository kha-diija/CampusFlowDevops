package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.ReservationDto;
import com.example.campusflow.dto.ReservationRequest;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Personnel;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    // ---- Les 3 dépendances du service, remplacées par des doublures ----
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private SalleRepository salleRepository;
    @Mock
    private DisponibiliteService disponibiliteService;

    // ---- Le vrai service, construit avec les doublures ci-dessus ----
    @InjectMocks
    private ReservationService reservationService;

    private static final long SALLE_ID = 10L;
    // Toujours dans le futur : le service refuse les réservations passées
    private final LocalDate demain = LocalDate.now().plusDays(1);

    private Etudiant etudiant;
    private Salle salle;

    @BeforeEach
    void setUp() {
        etudiant = new Etudiant();
        etudiant.setId(1L);
        etudiant.setRole(Role.ETUDIANT);

        salle = new Salle();
        salle.setId(SALLE_ID);
        salle.setNom("Salle A");
        salle.setBatiment("B1");
    }

    // =============== Méthodes utilitaires ===============

    private ReservationRequest requete(int heureDebut, int heureFin) {
        return new ReservationRequest(SALLE_ID, demain,
                LocalTime.of(heureDebut, 0), LocalTime.of(heureFin, 0), "Révision projet");
    }

    private Reservation reservation(Long id, Utilisateur proprietaire,
                                    StatutReservation statut, LocalDateTime debut) {
        Reservation r = new Reservation();
        r.setId(id);
        r.setSalle(salle);
        r.setUtilisateur(proprietaire);
        r.setDateDebut(debut);
        r.setDateFin(debut.plusHours(2));
        r.setMotif("Révision");
        r.setStatut(statut);
        return r;
    }

    /** Scénario "tout va bien" : salle trouvée, aucun conflit, save() renvoie l'entité avec un id. */
    private void preparerSalleLibre() {
        when(salleRepository.findByIdForUpdate(SALLE_ID)).thenReturn(Optional.of(salle));
        when(disponibiliteService.motifOccupation(eq(SALLE_ID), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(7L); // simule l'id généré par la base
            return r;
        });
    }

    // =============== creer() ===============

    @Test
    @DisplayName("RG-BOOK-01 : un étudiant crée une réservation CONFIRMEE")
    void RG_BOOK_01_etudiant_peut_creer_une_reservation() {
        preparerSalleLibre();

        ReservationDto dto = reservationService.creer(requete(8, 10), etudiant);

        assertEquals(7L, dto.id());
        assertEquals("RES-" + demain.getYear() + "-007", dto.reference());
        assertEquals(SALLE_ID, dto.salleId());
        assertEquals("Salle A", dto.salleNom());
        assertEquals("B1", dto.batiment());
        assertEquals(demain, dto.date());
        assertEquals(LocalTime.of(8, 0), dto.heureDebut());
        assertEquals(LocalTime.of(10, 0), dto.heureFin());
        assertEquals("CONFIRMEE", dto.statut());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class,
            names = {"PERSONNEL", "PERSONNEL_HABILITE", "GESTIONNAIRE_EMPLOI_DU_TEMPS"})
    @DisplayName("RG-BOOK-01 / RG-BOOK-10 : les autres rôles sont refusés (403)")
    void RG_BOOK_01_les_autres_roles_sont_refuses(Role role) {
        Personnel personnel = new Personnel();
        personnel.setId(2L);
        personnel.setRole(role);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.creer(requete(8, 10), personnel));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        // Le refus doit arriver AVANT tout accès à la base
        verifyNoInteractions(salleRepository, reservationRepository, disponibiliteService);
    }

    @Test
    @DisplayName("RG-BOOK-05 : heure de fin avant l'heure de début -> 400")
    void RG_BOOK_05_fin_avant_debut_est_refusee() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.creer(requete(10, 8), etudiant));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository, disponibiliteService);
    }

    @Test
    @DisplayName("RG-BOOK-05 : heure de fin égale à l'heure de début -> 400")
    void RG_BOOK_05_fin_egale_debut_est_refusee() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.creer(requete(10, 10), etudiant));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository, disponibiliteService);
    }

    @Test
    @DisplayName("Une réservation dans le passé est refusée (400)")
    void reservation_dans_le_passe_est_refusee() {
        ReservationRequest passee = new ReservationRequest(SALLE_ID, LocalDate.now().minusDays(1),
                LocalTime.of(8, 0), LocalTime.of(10, 0), "Révision");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.creer(passee, etudiant));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(salleRepository, reservationRepository, disponibiliteService);
    }

    @Test
    @DisplayName("RG-BOOK-04 : salle inexistante -> 404")
    void salle_inexistante_renvoie_404() {
        when(salleRepository.findByIdForUpdate(SALLE_ID)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.creer(requete(8, 10), etudiant));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    @DisplayName("RG-BOOK-06 : créneau occupé -> 409 avec le motif, rien n'est enregistré")
    void RG_BOOK_06_creneau_occupe_est_refuse_avec_un_message() {
        when(salleRepository.findByIdForUpdate(SALLE_ID)).thenReturn(Optional.of(salle));
        when(disponibiliteService.motifOccupation(eq(SALLE_ID), eq(demain), any(), any()))
                .thenReturn(Optional.of("La salle est occupée par un cours."));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.creer(requete(8, 10), etudiant));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("La salle est occupée par un cours.", ex.getReason());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Concurrence : la salle est chargée avec le verrou pessimiste")
    void la_salle_est_chargee_avec_le_verrou() {
        preparerSalleLibre();

        reservationService.creer(requete(8, 10), etudiant);

        verify(salleRepository).findByIdForUpdate(SALLE_ID);
        // findById ne pose pas de verrou : on ne doit jamais l'utiliser ici
        verify(salleRepository, never()).findById(any());
    }

    @Test
    @DisplayName("Les données enregistrées sont correctes (dates, motif nettoyé, statut)")
    void la_reservation_enregistree_contient_les_bonnes_donnees() {
        preparerSalleLibre();
        ReservationRequest req = new ReservationRequest(SALLE_ID, demain,
                LocalTime.of(14, 0), LocalTime.of(16, 0), "  Réunion de groupe  ");

        reservationService.creer(req, etudiant);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        Reservation enregistree = captor.getValue();

        assertEquals(StatutReservation.CONFIRMEE, enregistree.getStatut());
        assertEquals("Réunion de groupe", enregistree.getMotif());
        assertEquals(demain.atTime(14, 0), enregistree.getDateDebut());
        assertEquals(demain.atTime(16, 0), enregistree.getDateFin());
        assertEquals(etudiant, enregistree.getUtilisateur());
        assertEquals(salle, enregistree.getSalle());
    }

    // =============== mesReservations() ===============

    @Test
    @DisplayName("RG-BOOK-02 : la liste est demandée avec l'id de l'utilisateur connecté uniquement")
    void RG_BOOK_02_mes_reservations_utilise_l_id_de_l_utilisateur() {
        Reservation r1 = reservation(1L, etudiant, StatutReservation.CONFIRMEE, demain.atTime(8, 0));
        Reservation r2 = reservation(2L, etudiant, StatutReservation.ANNULEE, demain.plusDays(1).atTime(14, 0));
        when(reservationRepository.findByUtilisateurId(1L)).thenReturn(List.of(r1, r2));

        List<ReservationDto> resultat = reservationService.mesReservations(etudiant);

        assertEquals(2, resultat.size());
        assertEquals(1L, resultat.get(0).id());
        assertEquals("ANNULEE", resultat.get(1).statut());
        verify(reservationRepository).findByUtilisateurId(1L);
        verifyNoMoreInteractions(reservationRepository); // aucune autre lecture possible
    }

    @Test
    @DisplayName("Un étudiant sans réservation reçoit une liste vide")
    void mes_reservations_vide() {
        when(reservationRepository.findByUtilisateurId(1L)).thenReturn(List.of());

        assertEquals(0, reservationService.mesReservations(etudiant).size());
    }

    // =============== annuler() ===============

    @Test
    @DisplayName("RG-BOOK-03 : l'étudiant annule sa propre réservation")
    void RG_BOOK_03_etudiant_annule_sa_reservation() {
        Reservation r = reservation(5L, etudiant, StatutReservation.CONFIRMEE, demain.atTime(8, 0));
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));

        ReservationDto dto = reservationService.annuler(5L, etudiant);

        assertEquals("ANNULEE", dto.statut());
        assertEquals(StatutReservation.ANNULEE, r.getStatut());
    }

    @Test
    @DisplayName("RG-BOOK-03 : annuler la réservation d'un autre étudiant -> 403")
    void RG_BOOK_03_on_ne_peut_pas_annuler_la_reservation_d_un_autre() {
        Etudiant autre = new Etudiant();
        autre.setId(2L);
        autre.setRole(Role.ETUDIANT);
        Reservation r = reservation(5L, etudiant, StatutReservation.CONFIRMEE, demain.atTime(8, 0));
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.annuler(5L, autre));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertEquals(StatutReservation.CONFIRMEE, r.getStatut()); // inchangée
    }

    @Test
    @DisplayName("Annuler une réservation inexistante -> 404")
    void annuler_reservation_inexistante() {
        when(reservationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.annuler(99L, etudiant));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    @DisplayName("Annuler une réservation déjà annulée -> 400")
    void annuler_deux_fois_est_refuse() {
        Reservation r = reservation(5L, etudiant, StatutReservation.ANNULEE, demain.atTime(8, 0));
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.annuler(5L, etudiant));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("Annuler une réservation REFUSEE -> 400")
    void annuler_une_reservation_refusee_est_refuse() {
        Reservation r = reservation(5L, etudiant, StatutReservation.REFUSEE, demain.atTime(8, 0));
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.annuler(5L, etudiant));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("Une réservation déjà commencée ne peut plus être annulée -> 400")
    void annuler_une_reservation_commencee_est_refuse() {
        Reservation r = reservation(5L, etudiant, StatutReservation.CONFIRMEE,
                LocalDateTime.now().minusHours(1));
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.annuler(5L, etudiant));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals(StatutReservation.CONFIRMEE, r.getStatut());
    }
}