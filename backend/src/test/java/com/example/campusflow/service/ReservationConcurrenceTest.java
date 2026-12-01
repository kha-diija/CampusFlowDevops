package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.campusflow.dto.ReservationRequest;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.TypeSalle;
import com.example.campusflow.repository.SalleRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exigence du cahier des charges : deux demandes simultanées ne doivent pas confirmer
 * deux réservations incompatibles. Volontairement SANS @Transactional (voir en-tête du fichier).
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrenceTest {

    private static final int NB_DEMANDES = 5;

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private SalleRepository salleRepository;
    @Autowired
    private UtilisateurRepository utilisateurRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbc;

    private Salle salle;
    private final List<Etudiant> etudiants = new ArrayList<>();

    @BeforeEach
    void setUp() {
        Salle s = new Salle();
        s.setNom("Salle Test Concurrence");
        s.setBatiment("C");
        s.setCapacite(30);
        s.setType(TypeSalle.SALLE_COURS);
        salle = salleRepository.save(s);

        for (int i = 0; i < NB_DEMANDES; i++) {
            Etudiant e = new Etudiant();
            e.setNom("Conc");
            e.setPrenom("Etudiant" + i);
            e.setEmail("conc" + i + "@test.ma");
            e.setMotDePasse(passwordEncoder.encode("Secret@123"));
            e.setCne("CNE-CONC-" + i);
            e.setFiliere("Informatique");
            e.setRole(Role.ETUDIANT);
            etudiants.add(utilisateurRepository.save(e));
        }
    }

    @AfterEach
    void nettoyer() {
        jdbc.update("delete from reservation where salle_id = ?", salle.getId());
        salleRepository.deleteById(salle.getId());
        utilisateurRepository.deleteAll(etudiants);
        etudiants.clear();
    }

    @Test
    @DisplayName("Concurrence : 5 demandes simultanées pour le même créneau -> une seule est confirmée")
    void une_seule_reservation_sur_un_meme_creneau() throws Exception {
        ReservationRequest requete = new ReservationRequest(salle.getId(), LocalDate.now().plusDays(1),
                LocalTime.of(8, 0), LocalTime.of(10, 0), "Révision");

        ExecutorService pool = Executors.newFixedThreadPool(NB_DEMANDES);
        CountDownLatch prets = new CountDownLatch(NB_DEMANDES);
        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();
        AtomicInteger conflits = new AtomicInteger();
        List<Throwable> autresErreurs = new ArrayList<>();
        List<Future<?>> futures = new ArrayList<>();

        for (Etudiant etudiant : etudiants) {
            futures.add(pool.submit(() -> {
                prets.countDown();
                try {
                    depart.await();                       // tous les threads partent en même temps
                    reservationService.creer(requete, etudiant);
                    succes.incrementAndGet();
                } catch (ResponseStatusException ex) {
                    if (ex.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
                        conflits.incrementAndGet();
                    } else {
                        synchronized (autresErreurs) { autresErreurs.add(ex); }
                    }
                } catch (Throwable t) {
                    synchronized (autresErreurs) { autresErreurs.add(t); }
                }
            }));
        }

        prets.await(10, TimeUnit.SECONDS);
        depart.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertTrue(autresErreurs.isEmpty(), "Erreurs inattendues : " + autresErreurs);
        assertEquals(1, succes.get(), "Exactement une réservation doit être confirmée");
        assertEquals(NB_DEMANDES - 1, conflits.get(), "Toutes les autres doivent recevoir un 409");

        Integer enBase = jdbc.queryForObject(
                "select count(*) from reservation where salle_id = ?", Integer.class, salle.getId());
        assertEquals(1, enBase, "Une seule réservation doit exister en base");
    }
}