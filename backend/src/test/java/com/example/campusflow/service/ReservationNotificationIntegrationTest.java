package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.enums.TypeActivite;
import com.example.campusflow.enums.TypeReservation;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.NotificationRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:campusflow_notifications;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class ReservationNotificationIntegrationTest {

    @Autowired ReservationService reservationService;
    @Autowired UtilisateurRepository utilisateurRepository;
    @Autowired ClasseRepository classeRepository;
    @Autowired SalleRepository salleRepository;
    @Autowired ReservationRepository reservationRepository;
    @Autowired NotificationRepository notificationRepository;

    @Test
    void unResponsableDeClasseNeRecoitQuUneNotificationPourPlusieursClasses() {
        Administrateur admin = new Administrateur();
        admin.setNom("Admin"); admin.setPrenom("Test"); admin.setEmail("admin-notif@test.ma");
        admin.setMotDePasse("hash"); admin.setRole(Role.ADMIN); admin.setActif(true);
        admin = (Administrateur) utilisateurRepository.save(admin);

        Enseignant professeur = new Enseignant();
        professeur.setNom("Prof"); professeur.setPrenom("Test"); professeur.setEmail("prof-notif@test.ma");
        professeur.setMotDePasse("hash"); professeur.setRole(Role.PROF); professeur.setActif(true);
        professeur.setMatricule("MAT-NOTIF");
        professeur = (Enseignant) utilisateurRepository.save(professeur);

        Classe gi1 = classe("GI-NOTIF-1");
        Classe gi2 = classe("GI-NOTIF-2");
        gi1 = classeRepository.save(gi1);
        gi2 = classeRepository.save(gi2);

        Etudiant responsable = new Etudiant();
        responsable.setNom("Rep"); responsable.setPrenom("Test"); responsable.setEmail("rep-notif@test.ma");
        responsable.setMotDePasse("hash"); responsable.setRole(Role.ETUDIANT); responsable.setActif(true);
        responsable.setCne("CNE-NOTIF"); responsable.setResponsableClasse(true);
        responsable.setClasses(new ArrayList<>(List.of(gi1, gi2)));
        responsable = (Etudiant) utilisateurRepository.save(responsable);

        Salle salle = new Salle();
        salle.setNom("Salle notification"); salle.setCapacite(50); salle.setDisponible(true);
        salle = salleRepository.save(salle);

        ReservationPonctuelle reservation = new ReservationPonctuelle();
        reservation.setSalle(salle);
        reservation.setUtilisateur(professeur);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setTypeReservation(TypeReservation.PONCTUELLE);
        reservation.setTypeActivite(TypeActivite.EXAMEN);
        reservation.setMotif("Examen");
        reservation.setNombreParticipants(20);
        reservation.setDate(LocalDate.now().plusDays(5));
        reservation.setHeureDebut(LocalTime.of(10, 0));
        reservation.setHeureFin(LocalTime.of(11, 0));
        reservation.setClasses(new ArrayList<>(List.of(gi1, gi2)));
        reservation = (ReservationPonctuelle) reservationRepository.save(reservation);

        reservationService.accepter(reservation.getId(), admin);

        final Long responsableId = responsable.getId();
        var notifications = notificationRepository.findByUtilisateurIdOrderByDateEnvoiDesc(responsableId);
        long notificationsExamen = notifications.stream()
            .filter(notification -> notification.getCodeEvenement() != null
                && notification.getCodeEvenement().startsWith("RESERVATION_ACCEPTEE:"))
            .count();
        assertEquals(1, notificationsExamen);
        assertTrue(notifications.stream().anyMatch(notification ->
            notification.getCodeEvenement().endsWith(":REP:" + responsableId)));
    }

    private Classe classe(String nom) {
        Classe classe = new Classe();
        classe.setNom(nom);
        classe.setFiliere("Génie informatique");
        classe.setNiveau("Première année");
        return classe;
    }
}
