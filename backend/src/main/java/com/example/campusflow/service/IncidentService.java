package com.example.campusflow.service;

import com.example.campusflow.dto.IncidentDto;
import com.example.campusflow.dto.IncidentHistoryDto;
import com.example.campusflow.dto.IncidentRequest;
import com.example.campusflow.dto.IncidentStatusRequest;
import com.example.campusflow.dto.ReservationImpactDto;
import com.example.campusflow.entity.Historique;
import com.example.campusflow.entity.Incident;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.ReservationRecurrente;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutIncident;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.HistoriqueRepository;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class IncidentService {
    private static final String HISTORY_PREFIX = "INCIDENT_";
    private static final List<StatutReservation> RESERVATIONS_A_EXAMINER = List.of(
            StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE);

    private final IncidentRepository incidentRepository;
    private final SalleRepository salleRepository;
    private final ReservationRepository reservationRepository;
    private final HistoriqueRepository historiqueRepository;
    private final NotificationService notificationService;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void initialiserBlocagesDesIncidentsPreexistants() {
        incidentRepository.initialiserBlocagesIncidentsHistoriques();
    }

    @Transactional
    public IncidentDto signaler(IncidentRequest request, Utilisateur declarant) {
        if (declarant == null || declarant.getRole() == null) {
            throw erreur(HttpStatus.UNAUTHORIZED, "Utilisateur connecté introuvable.");
        }
        if (request == null || request.description() == null || request.description().isBlank()) {
            throw erreur(HttpStatus.BAD_REQUEST, "La description de l'incident est obligatoire.");
        }
        if (request.description().trim().length() > 2000) {
            throw erreur(HttpStatus.BAD_REQUEST, "La description ne peut pas dépasser 2000 caractères.");
        }
        if (request.salleId() == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "La salle concernée est obligatoire.");
        }
        Salle salle = salleRepository.findById(request.salleId())
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Salle introuvable."));
        Incident incident = new Incident();
        incident.setDescription(request.description().trim());
        incident.setDateSignalement(LocalDateTime.now());
        incident.setStatut(StatutIncident.NOUVEAU);
        incident.setBloquant(false);
        incident.setUtilisateur(declarant);
        incident.setSalle(salle);
        Incident saved = incidentRepository.save(incident);
        enregistrerHistorique(declarant, "INCIDENT_CREE:" + saved.getId(), null,
                "NOUVEAU;BLOQUANT=false;SALLE=" + salle.getId());
        notificationService.notifierAdmins("Nouvel incident signalé",
            declarant.getPrenom() + " " + declarant.getNom() + " a signalé un incident dans "
                + salle.getNom() + " : " + incident.getDescription(),
            "INCIDENT_CREE", "INCIDENT", saved.getId(), "INCIDENT_CREE:" + saved.getId());
        return toDto(saved, false);
    }

    @Transactional(readOnly = true)
    public List<IncidentDto> mes(Utilisateur utilisateur) {
        return incidentRepository.findByUtilisateurIdOrderByDateSignalementDesc(utilisateur.getId()).stream()
                .map(incident -> toDto(incident, false)).toList();
    }

    @Transactional(readOnly = true)
    public IncidentDto detail(Long id, Utilisateur utilisateur, boolean admin) {
        Incident incident = charger(id);
        if (!admin && !incident.getUtilisateur().getId().equals(utilisateur.getId())) {
            throw erreur(HttpStatus.FORBIDDEN, "Vous ne pouvez consulter que vos propres signalements.");
        }
        return toDto(incident, admin);
    }

    @Transactional(readOnly = true)
    public List<IncidentDto> administrer(StatutIncident statut, Long salleId, Long utilisateurId,
                                         LocalDate du, LocalDate au, String recherche) {
        if (du != null && au != null && au.isBefore(du)) {
            throw erreur(HttpStatus.BAD_REQUEST, "La date de fin de filtre précède la date de début.");
        }
        String needle = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        LocalDateTime from = du == null ? null : du.atStartOfDay();
        LocalDateTime to = au == null ? null : au.plusDays(1).atStartOfDay();
        return incidentRepository.findAll().stream()
                .filter(i -> statut == null || i.getStatut() == statut)
                .filter(i -> salleId == null || i.getSalle().getId().equals(salleId))
                .filter(i -> utilisateurId == null || i.getUtilisateur().getId().equals(utilisateurId))
                .filter(i -> from == null || !i.getDateSignalement().isBefore(from))
                .filter(i -> to == null || i.getDateSignalement().isBefore(to))
                .filter(i -> needle.isEmpty() || i.getSalle().getNom().toLowerCase(Locale.ROOT).contains(needle)
                        || (i.getUtilisateur().getPrenom() + " " + i.getUtilisateur().getNom())
                        .toLowerCase(Locale.ROOT).contains(needle)
                        || i.getDescription().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(Incident::getDateSignalement).reversed())
                .map(i -> toDto(i, true)).toList();
    }

    @Transactional
    public IncidentDto changerStatut(Long id, IncidentStatusRequest request, Utilisateur admin) {
        verifierAdmin(admin);
        if (request == null || request.statut() == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le nouveau statut est obligatoire.");
        }
        Incident incident = chargerEtVerrouillerSalle(id);
        StatutIncident oldStatus = incident.getStatut();
        boolean oldBlocking = Boolean.TRUE.equals(incident.getBloquant());
        StatutIncident newStatus = request.statut();
        boolean newBlocking = request.bloquant() == null ? oldBlocking : request.bloquant();

        if (oldBlocking && !newBlocking) {
            throw erreur(HttpStatus.CONFLICT,
                "Le blocage ne peut être retiré que par l'action explicite de levée après inspection.");
        }

        boolean validTransition = (oldStatus == StatutIncident.NOUVEAU && newStatus == StatutIncident.EN_COURS)
                || (oldStatus == StatutIncident.EN_COURS && newStatus == StatutIncident.RESOLU);
        boolean blockingOnlyChange = oldStatus == newStatus && oldStatus != StatutIncident.RESOLU
            && oldBlocking != newBlocking;
        if (!validTransition && !blockingOnlyChange) {
            throw erreur(HttpStatus.CONFLICT, "Transition refusée. Cycle autorisé : NOUVEAU → EN_COURS → RESOLU."
                    + " Un incident résolu ne se réouvre pas automatiquement.");
        }
        incident.setStatut(newStatus);
        incident.setBloquant(newBlocking);
        if (oldStatus != newStatus || oldBlocking != newBlocking) {
            enregistrerHistorique(admin, "INCIDENT_MODIFIE:" + id,
                    oldStatus + ";BLOQUANT=" + oldBlocking,
                    newStatus + ";BLOQUANT=" + newBlocking);
        }
        if (!oldBlocking && newBlocking) {
            notifierReservationsImpactees(incident, true);
        }
        return toDto(incident, true);
    }

    @Transactional
    public IncidentDto leverBlocage(Long id, Utilisateur admin) {
        verifierAdmin(admin);
        Incident incident = chargerEtVerrouillerSalle(id);
        if (!Boolean.TRUE.equals(incident.getBloquant())) {
            throw erreur(HttpStatus.CONFLICT, "Cet incident ne porte aucun blocage à lever.");
        }
        if (incident.getStatut() != StatutIncident.RESOLU) {
            throw erreur(HttpStatus.CONFLICT, "Le blocage ne peut être levé qu'après la résolution de l'incident.");
        }
        if (incidentRepository.existsBySalleIdAndBloquantTrueAndIdNot(incident.getSalle().getId(), id)) {
            throw erreur(HttpStatus.CONFLICT, "Un autre incident bloque encore cette salle.");
        }
        boolean adminAvailability = Boolean.TRUE.equals(incident.getSalle().getDisponible());
        incident.setBloquant(false);
        enregistrerHistorique(admin, "INCIDENT_BLOCAGE_LEVE:" + id,
                "BLOQUANT=true;SALLE_DISPONIBLE=" + adminAvailability,
                "BLOQUANT=false;SALLE_DISPONIBLE=" + adminAvailability);
        notifierReservationsImpactees(incident, false);
        return toDto(incident, true);
    }

    @Transactional(readOnly = true)
    public List<IncidentHistoryDto> historique(Long id, Utilisateur admin) {
        verifierAdmin(admin);
        charger(id);
        String suffix = ":" + id;
        return historiqueRepository.findByActionStartingWithOrderByDateActionDesc(HISTORY_PREFIX).stream()
                .filter(item -> item.getAction().endsWith(suffix))
                .map(item -> new IncidentHistoryDto(item.getId(), item.getAction(), item.getAncienneValeur(),
                        item.getNouvelleValeur(), item.getDateAction(), item.getUtilisateur().getId(),
                        item.getUtilisateur().getPrenom() + " " + item.getUtilisateur().getNom()))
                .toList();
    }

    @Transactional(readOnly = true)
    public IncidentStats statistiques() {
        return new IncidentStats(
                incidentRepository.count(),
                incidentRepository.countByStatut(StatutIncident.NOUVEAU),
                incidentRepository.countByStatut(StatutIncident.EN_COURS),
                incidentRepository.countByStatut(StatutIncident.RESOLU),
                incidentRepository.countByBloquantTrue());
    }

    private IncidentDto toDto(Incident incident, boolean includeReservations) {
        List<ReservationImpactDto> associated = includeReservations
                ? reservationRepository.findBySalleIdAndStatutIn(incident.getSalle().getId(), RESERVATIONS_A_EXAMINER)
                    .stream().map(this::reservationImpact).toList()
                : List.of();
        Utilisateur declarant = incident.getUtilisateur();
        return new IncidentDto(incident.getId(), incident.getDescription(), incident.getDateSignalement(),
                incident.getStatut(), Boolean.TRUE.equals(incident.getBloquant()), declarant.getId(),
                declarant.getPrenom() + " " + declarant.getNom(), incident.getSalle().getId(),
                incident.getSalle().getNom(), associated);
    }

    private ReservationImpactDto reservationImpact(Reservation reservation) {
        LocalDate date = null;
        LocalTime start = null;
        LocalTime end = null;
        if (reservation instanceof ReservationPonctuelle ponctuelle) {
            date = ponctuelle.getDate(); start = ponctuelle.getHeureDebut(); end = ponctuelle.getHeureFin();
        } else if (reservation instanceof ReservationRecurrente recurrence) {
            date = recurrence.getDateDebut(); start = recurrence.getHeureDebut(); end = recurrence.getHeureFin();
        }
        return new ReservationImpactDto(reservation.getId(), "RES-" + reservation.getId(), reservation.getStatut(),
                reservation.getUtilisateur().getPrenom() + " " + reservation.getUtilisateur().getNom(), date, start, end);
    }

    private void notifierReservationsImpactees(Incident incident, boolean bloquee) {
        List<Reservation> reservations = reservationRepository.findBySalleIdAndStatutIn(
            incident.getSalle().getId(), RESERVATIONS_A_EXAMINER);
        reservations.stream()
            .map(Reservation::getUtilisateur)
            .filter(java.util.Objects::nonNull)
            .distinct()
            .forEach(destinataire -> notificationService.notifier(
                destinataire,
                bloquee ? "Salle temporairement indisponible" : "Salle de nouveau disponible",
                bloquee
                    ? "La salle " + incident.getSalle().getNom() + " est temporairement indisponible suite à un incident. Votre réservation peut être affectée."
                    : "La salle " + incident.getSalle().getNom() + " est de nouveau disponible.",
                "DISPONIBILITE_MODIFIEE", "INCIDENT", incident.getId(),
                "INCIDENT_DISPO:" + incident.getId() + ":" + (bloquee ? "BLOCAGE" : "LEVEE")
                    + ":USER:" + destinataire.getId()));
    }

    private Incident charger(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Incident introuvable."));
    }

        private Incident chargerEtVerrouillerSalle(Long id) {
        Incident initial = charger(id);
        salleRepository.findByIdForUpdate(initial.getSalle().getId())
            .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Salle introuvable."));
        return incidentRepository.findByIdForUpdate(id)
            .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Incident introuvable."));
        }

    private void verifierAdmin(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getRole() != Role.ADMIN) {
            throw erreur(HttpStatus.FORBIDDEN, "Une autorisation administrateur est requise.");
        }
    }

    private void enregistrerHistorique(Utilisateur utilisateur, String action, String oldValue, String newValue) {
        Historique history = new Historique();
        history.setUtilisateur(utilisateur);
        history.setAction(action);
        history.setAncienneValeur(oldValue);
        history.setNouvelleValeur(newValue);
        history.setDateAction(LocalDateTime.now());
        historiqueRepository.save(history);
    }

    private ResponseStatusException erreur(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    public record IncidentStats(long total, long nouveaux, long enCours, long resolus, long sallesBloquees) { }
}
