package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.OccupationDto;
import com.example.campusflow.entity.CreneauCours;
import com.example.campusflow.entity.IndisponibiliteSalle;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.CreneauCoursRepository;
import com.example.campusflow.repository.IndisponibiliteSalleRepository;
import com.example.campusflow.repository.ReservationRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DisponibiliteServiceTest {

    @Mock
    private CreneauCoursRepository cours;
    @Mock
    private IndisponibiliteSalleRepository indisponibilites;
    @Mock
    private ReservationRepository reservations;

    @InjectMocks
    private DisponibiliteService service;

    private static final Long SALLE = 10L;
    private final LocalDate jour = LocalDate.now().plusDays(1);
    private final LocalTime debut = LocalTime.of(10, 0);
    private final LocalTime fin = LocalTime.of(12, 0);

    // Les mêmes bornes que celles calculées par le service
    private final LocalDateTime d = jour.atTime(debut);
    private final LocalDateTime f = jour.atTime(fin);

    // =============== motifOccupation() : RG-BOOK-06, 07, 08, 09 ===============

    @Test
    @DisplayName("RG-BOOK-06 : aucune occupation -> salle libre, et les 3 contrôles sont faits avec les bonnes bornes")
    void salle_libre() {
        // Aucun when() : un mock renvoie false par défaut

        Optional<String> motif = service.motifOccupation(SALLE, jour, debut, fin);

        assertTrue(motif.isEmpty());
        verify(cours).existsBySalleIdAndDateAndHeureDebutLessThanAndHeureFinGreaterThan(SALLE, jour, fin, debut);
        verify(indisponibilites)
                .existsBySalleIdAndActiveTrueAndDateDebutLessThanAndDateFinGreaterThan(SALLE, f, d);
        // Seules les réservations CONFIRMEE comptent : une réservation annulée libère le créneau
        verify(reservations).existsBySalleIdAndStatutAndDateDebutLessThanAndDateFinGreaterThan(
                SALLE, StatutReservation.CONFIRMEE, f, d);
    }

    @Test
    @DisplayName("RG-BOOK-07 : un cours sur le créneau -> occupé, et on s'arrête là")
    void RG_BOOK_07_cours_bloque_la_reservation() {
        when(cours.existsBySalleIdAndDateAndHeureDebutLessThanAndHeureFinGreaterThan(SALLE, jour, fin, debut))
                .thenReturn(true);

        Optional<String> motif = service.motifOccupation(SALLE, jour, debut, fin);

        assertEquals("La salle est occupée par un cours sur ce créneau.", motif.orElseThrow());
        // Priorité : le cours est testé en premier, les autres contrôles ne sont même pas lancés
        verifyNoInteractions(indisponibilites, reservations);
    }

    @Test
    @DisplayName("RG-BOOK-09 : une indisponibilité active -> salle indisponible")
    void RG_BOOK_09_indisponibilite_bloque_la_reservation() {
        when(indisponibilites.existsBySalleIdAndActiveTrueAndDateDebutLessThanAndDateFinGreaterThan(SALLE, f, d))
                .thenReturn(true);

        Optional<String> motif = service.motifOccupation(SALLE, jour, debut, fin);

        assertEquals("La salle est indisponible sur cette période.", motif.orElseThrow());
        verifyNoInteractions(reservations);
    }

    @Test
    @DisplayName("RG-BOOK-08 : une réservation confirmée sur le créneau -> déjà réservé")
    void RG_BOOK_08_reservation_confirmee_bloque_la_reservation() {
        when(reservations.existsBySalleIdAndStatutAndDateDebutLessThanAndDateFinGreaterThan(
                SALLE, StatutReservation.CONFIRMEE, f, d)).thenReturn(true);

        Optional<String> motif = service.motifOccupation(SALLE, jour, debut, fin);

        assertEquals("Ce créneau est déjà réservé.", motif.orElseThrow());
    }

    // =============== occupations() : affichage des créneaux occupés ===============

    @Test
    @DisplayName("Aucune occupation -> liste vide")
    void occupations_vide() {
        assertTrue(service.occupations(SALLE, jour).isEmpty());
    }

    @Test
    @DisplayName("Cours, réservation et indisponibilité sont fusionnés et triés par heure")
    void occupations_triees_par_heure() {
        CreneauCours cc = new CreneauCours();
        cc.setHeureDebut(LocalTime.of(14, 0));
        cc.setHeureFin(LocalTime.of(16, 0));
        cc.setMatiere("Java");
        cc.setGroupe("GI5");
        when(cours.findBySalleIdAndDateOrderByHeureDebutAsc(SALLE, jour)).thenReturn(List.of(cc));

        Reservation r = new Reservation();
        r.setDateDebut(jour.atTime(8, 0));
        r.setDateFin(jour.atTime(10, 0));
        r.setMotif("Secret");
        when(reservations.findBySalleIdAndStatutAndDateDebutLessThanAndDateFinGreaterThanOrderByDateDebutAsc(
                SALLE, StatutReservation.CONFIRMEE, jour.plusDays(1).atStartOfDay(), jour.atStartOfDay()))
                .thenReturn(List.of(r));

        IndisponibiliteSalle i = new IndisponibiliteSalle();
        i.setDateDebut(jour.atTime(11, 0));
        i.setDateFin(jour.atTime(12, 0));
        i.setMotif("Fuite d'eau");
        when(indisponibilites
                .findBySalleIdAndActiveTrueAndDateDebutLessThanAndDateFinGreaterThanOrderByDateDebutAsc(
                        SALLE, jour.plusDays(1).atStartOfDay(), jour.atStartOfDay()))
                .thenReturn(List.of(i));

        List<OccupationDto> resultat = service.occupations(SALLE, jour);

        assertEquals(3, resultat.size());
        assertEquals("RESERVATION", resultat.get(0).type());      // 08:00
        assertEquals("INDISPONIBILITE", resultat.get(1).type());  // 11:00
        assertEquals("COURS", resultat.get(2).type());            // 14:00
        assertEquals("Java · GI5", resultat.get(2).libelle());
        assertEquals("Fuite d'eau", resultat.get(1).libelle());

        // Confidentialité : le motif saisi par l'étudiant ne doit jamais apparaître
        assertEquals("Réservée", resultat.get(0).libelle());
        assertFalse(resultat.get(0).libelle().contains("Secret"));
    }

    @Test
    @DisplayName("Une indisponibilité qui déborde sur plusieurs jours est tronquée à la journée")
    void occupations_tronquees_a_la_journee() {
        IndisponibiliteSalle longue = new IndisponibiliteSalle();
        longue.setDateDebut(jour.minusDays(1).atTime(22, 0)); // commence la veille
        longue.setDateFin(jour.plusDays(1).atTime(6, 0));     // finit le lendemain
        longue.setMotif("Travaux");
        when(indisponibilites
                .findBySalleIdAndActiveTrueAndDateDebutLessThanAndDateFinGreaterThanOrderByDateDebutAsc(
                        SALLE, jour.plusDays(1).atStartOfDay(), jour.atStartOfDay()))
                .thenReturn(List.of(longue));

        List<OccupationDto> resultat = service.occupations(SALLE, jour);

        assertEquals(1, resultat.size());
        assertEquals(LocalTime.MIDNIGHT, resultat.get(0).heureDebut());
        assertEquals(LocalTime.of(23, 59), resultat.get(0).heureFin());
    }
}