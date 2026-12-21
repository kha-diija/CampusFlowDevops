package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.campusflow.dto.ReservationDto;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.enums.TypeActivite;
import com.example.campusflow.enums.TypeReservation;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.HistoriqueRepository;
import com.example.campusflow.repository.NotificationRepository;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrenceTest {
    @Autowired ReservationService service;
    @Autowired ReservationRepository reservationRepository;
    @Autowired HistoriqueRepository historiqueRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired SalleRepository salleRepository;
    @Autowired UtilisateurRepository utilisateurRepository;

    private Salle salle;
    private Administrateur admin;
    private final List<Etudiant> etudiants = new ArrayList<>();
    private final List<Long> reservationIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        salle = new Salle(); salle.setNom("Salle verrou concurrence"); salle.setCapacite(50); salle.setDisponible(true);
        salle = salleRepository.save(salle);
        for (int i = 0; i < 2; i++) {
            Etudiant student = new Etudiant(); student.setNom("Test"); student.setPrenom("Etudiant" + i);
            student.setEmail("concurrence" + i + "@test.ma"); student.setMotDePasse("hash");
            student.setCne("CNE-CONC-" + i); student.setRole(Role.ETUDIANT); student.setResponsableClasse(true);
            etudiants.add(utilisateurRepository.save(student));
        }
        admin = new Administrateur(); admin.setNom("Admin"); admin.setPrenom("Test");
        admin.setEmail("admin-concurrence@test.ma"); admin.setMotDePasse("hash"); admin.setRole(Role.ADMIN);
        admin = (Administrateur) utilisateurRepository.save(admin);

        LocalDate date = LocalDate.now().plusDays(5);
        for (Etudiant student : etudiants) {
            ReservationPonctuelle request = new ReservationPonctuelle();
            request.setSalle(salle); request.setUtilisateur(student); request.setDate(date);
            request.setHeureDebut(LocalTime.of(10, 0)); request.setHeureFin(LocalTime.of(11, 0));
            request.setMotif("Créneau concurrent"); request.setNombreParticipants(10);
            request.setStatut(StatutReservation.EN_ATTENTE); request.setTypeReservation(TypeReservation.PONCTUELLE);
            request.setTypeActivite(TypeActivite.REUNION);
            reservationIds.add(reservationRepository.save(request).getId());
        }
    }

    @AfterEach
    void cleanUp() {
        reservationRepository.deleteAllById(reservationIds);
        historiqueRepository.deleteAll();
        notificationRepository.deleteAll();
        utilisateurRepository.deleteAll(etudiants);
        if (admin != null && admin.getId() != null) utilisateurRepository.deleteById(admin.getId());
        if (salle != null && salle.getId() != null) salleRepository.deleteById(salle.getId());
    }

    @Test
    void uneSeuleDemandeChevauchanteEstAccepteeQuandLesDecisionsSontSimultanees() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        List<Future<?>> tasks = new ArrayList<>();
        for (Long id : reservationIds) {
            tasks.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(5, TimeUnit.SECONDS);
                    ReservationDto result = service.accepter(id, admin);
                    if (result.statut() == StatutReservation.ACCEPTEE) successes.incrementAndGet();
                } catch (ResponseStatusException exception) {
                    if (exception.getStatusCode() == HttpStatus.CONFLICT) conflicts.incrementAndGet();
                    else throw exception;
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(exception);
                }
            }));
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        for (Future<?> task : tasks) task.get(20, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, successes.get());
        assertEquals(1, conflicts.get());
        assertEquals(1, reservationRepository.findBySalleIdAndStatutIn(salle.getId(),
                List.of(StatutReservation.ACCEPTEE)).size());
    }
}
