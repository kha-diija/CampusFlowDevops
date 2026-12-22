package com.example.campusflow.service;

import com.example.campusflow.dto.AnnulationReservationRequest;
import com.example.campusflow.dto.DemandeAnnulationDto;
import com.example.campusflow.dto.OccurrenceReservationDto;
import com.example.campusflow.dto.ReservationDto;
import com.example.campusflow.dto.ReservationRequest;
import com.example.campusflow.dto.ReservationHistoriqueDto;
import com.example.campusflow.entity.AffectationAnnuelle;
import com.example.campusflow.entity.AnneeUniversitaire;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.ClubAssociation;
import com.example.campusflow.entity.Equipement;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Historique;
import com.example.campusflow.entity.OccurrenceReservation;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.ReservationPonctuelle;
import com.example.campusflow.entity.ReservationRecurrente;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.enums.TypeReservation;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.EquipementRepository;
import com.example.campusflow.repository.EtudiantRepository;
import com.example.campusflow.repository.HistoriqueRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final LocalTime OUVERTURE = LocalTime.of(8, 0);
    private static final LocalTime FERMETURE = LocalTime.of(18, 0);
    private static final int DELAI_MINIMUM_HEURES = 48;
    private static final Set<StatutReservation> STATUTS_OCCUPANTS = Set.of(
            StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE);
    private static final String PREFIX_ANNULATION = "RESERVATION_ANNULATION_DEMANDEE:";
    private static final String PORTEE_TOUTES = "TOUTES";
    private static final String PORTEE_UNIQUE = "UNIQUE";
    private static final String PORTEE_FUTURES = "FUTURES";
    private static final Set<com.example.campusflow.enums.TypeActivite> ACTIVITES_PROF = Set.of(
            com.example.campusflow.enums.TypeActivite.COURS_RATTRAPAGE,
            com.example.campusflow.enums.TypeActivite.EXAMEN,
            com.example.campusflow.enums.TypeActivite.SEANCE_REMPLACEMENT,
            com.example.campusflow.enums.TypeActivite.REUNION_PEDAGOGIQUE,
            com.example.campusflow.enums.TypeActivite.AUTRE);
    private static final Set<com.example.campusflow.enums.TypeActivite> ACTIVITES_ETUDIANT = Set.of(
            com.example.campusflow.enums.TypeActivite.REUNION,
            com.example.campusflow.enums.TypeActivite.EVENEMENT,
            com.example.campusflow.enums.TypeActivite.ACTIVITE_CLUB,
            com.example.campusflow.enums.TypeActivite.AUTRE);
    private static final Set<com.example.campusflow.enums.TypeActivite> ACTIVITES_NOTIFICATION_CLASSE = Set.of(
            com.example.campusflow.enums.TypeActivite.EXAMEN,
            com.example.campusflow.enums.TypeActivite.COURS_RATTRAPAGE,
            com.example.campusflow.enums.TypeActivite.SEANCE_REMPLACEMENT);

    private final ReservationRepository reservationRepository;
    private final SalleRepository salleRepository;
    private final EquipementRepository equipementRepository;
    private final ClasseRepository classeRepository;
    private final ClubAssociationRepository clubRepository;
    private final AnneeUniversitaireRepository anneeRepository;
    private final HistoriqueRepository historiqueRepository;
    private final DisponibiliteService disponibiliteService;
    private final NotificationService notificationService;
    private final EtudiantRepository etudiantRepository;

    @Transactional
    public ReservationDto creer(ReservationRequest request, Utilisateur demandeur) {
        verifierRoleDemandeur(demandeur);
        verifierActivite(demandeur, request.getTypeActivite());
        if (request.getTypeReservation() == TypeReservation.RECURRENTE && demandeur.getRole() != Role.ETUDIANT) {
            throw erreur(HttpStatus.FORBIDDEN, "Les réservations récurrentes sont réservées aux étudiants.");
        }
        if ((request.getTypeActivite() == com.example.campusflow.enums.TypeActivite.EXAMEN
                || request.getTypeActivite() == com.example.campusflow.enums.TypeActivite.COURS_RATTRAPAGE)
                && (request.getClasseIds() == null || request.getClasseIds().isEmpty())) {
            throw erreur(HttpStatus.BAD_REQUEST,
                "La ou les classes concernées sont obligatoires pour un examen ou un cours de rattrapage.");
        }
        verifierMotifEtHoraires(request.getHeureDebut(), request.getHeureFin(), request.getMotif());
        int participants = request.getNombreParticipants() == null ? 1 : request.getNombreParticipants();

        Reservation reservation;
        List<PlageDemandee> plages;
        if (request.getTypeReservation() == TypeReservation.PONCTUELLE) {
            if (request.getDate() == null) throw erreur(HttpStatus.BAD_REQUEST, "La date de réservation est obligatoire.");
            verifierDelai(request.getDate().atTime(request.getHeureDebut()));
            ReservationPonctuelle ponctuelle = new ReservationPonctuelle();
            ponctuelle.setDate(request.getDate());
            ponctuelle.setHeureDebut(request.getHeureDebut());
            ponctuelle.setHeureFin(request.getHeureFin());
            reservation = ponctuelle;
            plages = List.of(new PlageDemandee(request.getDate(), request.getHeureDebut(), request.getHeureFin()));
        } else if (request.getTypeReservation() == TypeReservation.RECURRENTE) {
            reservation = construireRecurrence(request);
            plages = ((ReservationRecurrente) reservation).getOccurrences().stream()
                    .map(o -> new PlageDemandee(o.getDate(), o.getHeureDebut(), o.getHeureFin())).toList();
            if (plages.isEmpty()) throw erreur(HttpStatus.BAD_REQUEST, "La récurrence ne génère aucune occurrence.");
            plages.forEach(p -> verifierDelai(p.date().atTime(p.debut())));
        } else {
            throw erreur(HttpStatus.BAD_REQUEST, "Le type de réservation est obligatoire.");
        }

        Salle salle = salleRepository.findByIdForUpdate(request.getSalleId())
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Salle introuvable."));
        if (!Boolean.TRUE.equals(salle.getDisponible())) {
            throw erreur(HttpStatus.CONFLICT, "La salle est désactivée.");
        }
        if (participants < 1 || participants > salle.getCapacite()) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le nombre de participants doit être compris entre 1 et la capacité de la salle ("
                    + salle.getCapacite() + ").");
        }
        appliquerRelationsEtVerifier(salle, demandeur, request, reservation);
        List<String> conflits = new ArrayList<>();
        for (PlageDemandee plage : plages) {
            disponibiliteService.motifOccupation(salle.getId(), plage.date(), plage.debut(), plage.fin())
                    .ifPresent(motif -> conflits.add(plage.date() + " : " + motif));
        }
        if (!conflits.isEmpty()) {
            throw erreur(HttpStatus.CONFLICT, "Créneaux indisponibles : " + String.join(" ; ", conflits));
        }
        reservation.setSalle(salle);
        reservation.setUtilisateur(demandeur);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setMotif(request.getMotif().trim());
        reservation.setNombreParticipants(participants);
        reservation.setTypeActivite(request.getTypeActivite());
        reservation.setTypeReservation(request.getTypeReservation());
        Reservation saved = reservationRepository.save(reservation);
        enregistrerHistorique(demandeur, "RESERVATION_CREEE:" + saved.getId(), null, "EN_ATTENTE");
        notifierNouvelleDemande(saved);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> mesReservations(Utilisateur utilisateur) {
        return reservationRepository.findByUtilisateurIdOrderByDateCreationDesc(utilisateur.getId()).stream()
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ReservationDto detail(Long id, Utilisateur utilisateur, boolean admin) {
        Reservation reservation = charger(id);
        if (!admin && !reservation.getUtilisateur().getId().equals(utilisateur.getId())) {
            throw erreur(HttpStatus.FORBIDDEN, "Vous ne pouvez consulter que vos propres demandes.");
        }
        return toDto(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> toutes(String statut, String type, Long demandeurId, Long salleId,
                                       LocalDate du, LocalDate au) {
        return reservationRepository.findAll().stream()
                .filter(r -> statut == null || statut.isBlank() || r.getStatut().name().equalsIgnoreCase(statut))
                .filter(r -> type == null || type.isBlank() || r.getTypeReservation().name().equalsIgnoreCase(type))
                .filter(r -> demandeurId == null || r.getUtilisateur().getId().equals(demandeurId))
                .filter(r -> salleId == null || r.getSalle().getId().equals(salleId))
                .filter(r -> au == null || premiereDate(r) == null || !premiereDate(r).isAfter(au))
                .filter(r -> du == null || derniereDate(r) == null || !derniereDate(r).isBefore(du))
                .sorted(Comparator.comparingInt(this::priorite).thenComparing(Reservation::getDateCreation,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toDto).toList();
    }

    @Transactional
    public ReservationDto accepter(Long id, Utilisateur admin) {
        verifierAdmin(admin);
        Reservation reservation = reservationRepository.findByIdForUpdate(id)
            .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE) {
            throw erreur(HttpStatus.CONFLICT, "Seule une demande en attente peut être acceptée.");
        }
        salleRepository.findByIdForUpdate(reservation.getSalle().getId())
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Salle introuvable."));
        List<String> conflits = new ArrayList<>();
        for (PlageDemandee plage : plages(reservation)) {
            disponibiliteService.motifOccupation(reservation.getSalle().getId(), plage.date(), plage.debut(),
                    plage.fin(), reservation.getId(), false)
                    .ifPresent(reason -> conflits.add(plage.date() + " : " + reason));
        }
        if (!conflits.isEmpty()) {
            throw erreur(HttpStatus.CONFLICT, "La demande ne peut pas être acceptée : " + String.join(" ; ", conflits));
        }
        reservation.setStatut(StatutReservation.ACCEPTEE);
        mettreAJourStatutOccurrences(reservation, StatutReservation.ACCEPTEE);
        enregistrerHistorique(admin, "RESERVATION_ACCEPTEE:" + id, "EN_ATTENTE", "ACCEPTEE");
        notifierAcceptation(reservation);
        return toDto(reservation);
    }

    @Transactional
    public ReservationDto refuser(Long id, String motif, Utilisateur admin) {
        verifierAdmin(admin);
        if (motif == null || motif.isBlank()) throw erreur(HttpStatus.BAD_REQUEST, "Le motif de refus est obligatoire.");
        Reservation reservation = reservationRepository.findByIdForUpdate(id)
            .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE) {
            throw erreur(HttpStatus.CONFLICT, "Seule une demande en attente peut être refusée.");
        }
        reservation.setStatut(StatutReservation.REFUSEE);
        reservation.setMotifRefus(motif.trim());
        mettreAJourStatutOccurrences(reservation, StatutReservation.REFUSEE);
        enregistrerHistorique(admin, "RESERVATION_REFUSEE:" + id, "EN_ATTENTE", "REFUSEE:" + motif.trim());
        notifierRefus(reservation, motif.trim());
        return toDto(reservation);
    }

    @Transactional
    public ReservationDto annulerOuDemanderAnnulation(Long id, Utilisateur utilisateur) {
        return annulerOuDemanderAnnulation(id, utilisateur, null);
    }

    @Transactional
    public ReservationDto annulerOuDemanderAnnulation(Long id, Utilisateur utilisateur,
                                                       AnnulationReservationRequest request) {
        Reservation reservation = reservationRepository.findByIdForUpdate(id)
            .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (!reservation.getUtilisateur().getId().equals(utilisateur.getId()) && utilisateur.getRole() != Role.ADMIN) {
            throw erreur(HttpStatus.FORBIDDEN, "Vous ne pouvez modifier que vos propres demandes.");
        }
        Long occurrenceId = request == null ? null : request.occurrenceId();
        String portee = normaliserPortee(request == null ? null : request.portee(), occurrenceId);
        if (!(reservation instanceof ReservationRecurrente) && (occurrenceId != null || !"TOUTES".equals(portee))) {
            throw erreur(HttpStatus.BAD_REQUEST, "Cette réservation ne possède pas d'occurrences à annuler séparément.");
        }
        verifierCibleAnnulation(reservation, occurrenceId, portee);

        if (reservation.getStatut() == StatutReservation.EN_ATTENTE) {
            appliquerAnnulation(reservation, occurrenceId, portee);
            Historique annulation = enregistrerHistorique(utilisateur, "RESERVATION_ANNULEE:" + id, "EN_ATTENTE",
                "ANNULEE" + detailPortee(occurrenceId, portee));
            notifierAnnulationDemande(reservation, annulation.getId(), occurrenceId, portee, false);
        } else if (reservation.getStatut() == StatutReservation.ACCEPTEE) {
            String action = PREFIX_ANNULATION + id;
            if (historiqueRepository.existsByActionAndNouvelleValeurStartingWith(action, "DEMANDE_EN_ATTENTE")) {
                throw erreur(HttpStatus.CONFLICT, "Une demande d'annulation est déjà en cours d'examen.");
            }
            Historique demande = enregistrerHistorique(utilisateur, action, "ACCEPTEE",
                encoderDemandeAnnulation(occurrenceId, portee));
            notifierAnnulationDemande(reservation, demande.getId(), occurrenceId, portee, true);
        } else {
            throw erreur(HttpStatus.CONFLICT, "Cette réservation ne peut plus être annulée.");
        }
        return toDto(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> demandesAnnulation() {
        return demandesAnnulationDetail().stream().map(DemandeAnnulationDto::reservation).toList();
    }

    @Transactional(readOnly = true)
    public List<DemandeAnnulationDto> demandesAnnulationDetail() {
        return historiqueRepository.findByActionStartingWithOrderByDateActionDesc(PREFIX_ANNULATION).stream()
            .filter(this::estDemandeEnAttente)
            .map(demande -> {
                Reservation reservation = reservationRepository.findById(idDepuisAction(demande.getAction())).orElse(null);
                if (reservation == null) {
                    return null;
                }
                DemandeAnnulationPortee cible = decoderDemandeAnnulation(demande.getNouvelleValeur());
                OccurrenceReservation occurrence = trouverOccurrence(reservation, cible.occurrenceId());
                return new DemandeAnnulationDto(demande.getId(), toDto(reservation),
                    cible.occurrenceId(), occurrence == null ? null : occurrence.getDate(),
                    occurrence == null ? null : occurrence.getHeureDebut(),
                    occurrence == null ? null : occurrence.getHeureFin(), cible.portee(),
                    reservation.getMotif(),
                    demande.getUtilisateur().getPrenom() + " " + demande.getUtilisateur().getNom());
            })
            .filter(java.util.Objects::nonNull)
            .toList();
    }

        @Transactional(readOnly = true)
        public List<ReservationHistoriqueDto> historique(Long id) {
        charger(id);
        String suffix = ":" + id;
        return historiqueRepository.findByActionStartingWithOrderByDateActionDesc("RESERVATION_").stream()
            .filter(item -> item.getAction().endsWith(suffix))
            .map(item -> new ReservationHistoriqueDto(item.getId(), item.getAction(), item.getAncienneValeur(),
                item.getNouvelleValeur(), item.getDateAction(), item.getUtilisateur().getId(),
                item.getUtilisateur().getPrenom() + " " + item.getUtilisateur().getNom()))
            .toList();
        }

    @Transactional
    public ReservationDto traiterAnnulation(Long id, boolean accepter, String motif, Utilisateur admin) {
        verifierAdmin(admin);
        Reservation reservation = reservationRepository.findByIdForUpdate(id)
            .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        Historique demande = historiqueRepository.findByActionStartingWithOrderByDateActionDesc(PREFIX_ANNULATION + id)
                .stream().filter(this::estDemandeEnAttente).findFirst()
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Aucune demande d'annulation en attente."));
        if (!accepter && (motif == null || motif.isBlank())) {
            throw erreur(HttpStatus.BAD_REQUEST, "Un motif est obligatoire pour refuser l'annulation.");
        }
        DemandeAnnulationPortee cible = decoderDemandeAnnulation(demande.getNouvelleValeur());
        if (accepter) {
            salleRepository.findByIdForUpdate(reservation.getSalle().getId());
            appliquerAnnulation(reservation, cible.occurrenceId(), cible.portee());
        }
        String decision = accepter ? "ACCEPTEE" : "REFUSEE:" + motif.trim();
        demande.setNouvelleValeur(decision);
        enregistrerHistorique(admin, "DECISION_ANNULATION:" + id, "DEMANDE_EN_ATTENTE"
            + detailPortee(cible.occurrenceId(), cible.portee()), decision);
        notifierDecisionAnnulation(reservation, demande.getId(), accepter, motif);
        return toDto(reservation);
    }

    @Transactional
    public void expirerReservationsTerminees() {
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> reservations = reservationRepository.findAll();
        for (Reservation reservation : reservations) {
            if (reservation.getStatut() != StatutReservation.ACCEPTEE) {
                continue;
            }
            if (reservation instanceof ReservationPonctuelle ponctuelle) {
                if (!ponctuelle.getDate().atTime(ponctuelle.getHeureFin()).isAfter(now)) {
                    reservation.setStatut(StatutReservation.TERMINEE);
                }
            } else if (reservation instanceof ReservationRecurrente recurrente) {
                for (OccurrenceReservation occurrence : recurrente.getOccurrences()) {
                    if (occurrence.getStatut() == StatutReservation.ACCEPTEE
                        && !occurrence.getDate().atTime(occurrence.getHeureFin()).isAfter(now)) {
                        occurrence.setStatut(StatutReservation.TERMINEE);
                    }
                }
                boolean active = recurrente.getOccurrences().stream()
                    .anyMatch(occurrence -> estActive(occurrence.getStatut()));
                if (!active) {
                    recurrente.setStatut(StatutReservation.TERMINEE);
                }
            }
        }
        reservationRepository.saveAll(reservations);
    }

    @Transactional(readOnly = true)
    public List<OccurrenceReservationDto> occurrences(Long id, Utilisateur utilisateur, boolean admin) {
        Reservation reservation = charger(id);
        if (!admin && !reservation.getUtilisateur().getId().equals(utilisateur.getId())) {
            throw erreur(HttpStatus.FORBIDDEN, "Vous ne pouvez consulter que vos propres demandes.");
        }
        if (!(reservation instanceof ReservationRecurrente recurrente)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Cette réservation n'est pas récurrente.");
        }
        return recurrente.getOccurrences().stream().map(o -> new OccurrenceReservationDto(o.getId(), o.getDate(),
                o.getHeureDebut(), o.getHeureFin(), o.getStatut())).toList();
    }

    private ReservationRecurrente construireRecurrence(ReservationRequest request) {
        if (request.getDateDebut() == null || request.getDateFin() == null || request.getFrequence() == null
                || request.getAnneeUniversitaireId() == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Dates, fréquence et année universitaire sont obligatoires pour une récurrence.");
        }
        if (request.getDateFin().isBefore(request.getDateDebut())) {
            throw erreur(HttpStatus.BAD_REQUEST, "La date de fin doit être postérieure ou égale à la date de début.");
        }
        if (ChronoUnit.DAYS.between(request.getDateDebut(), request.getDateFin()) > 366) {
            throw erreur(HttpStatus.BAD_REQUEST, "La période récurrente ne peut pas dépasser 367 jours.");
        }
        String frequence = normaliserFrequence(request.getFrequence());
        List<DayOfWeek> jours = normaliserJours(request.getJours());
        if (!frequence.equals("QUOTIDIENNE") && jours.isEmpty()) {
            throw erreur(HttpStatus.BAD_REQUEST, "Sélectionnez au moins un jour pour cette récurrence.");
        }
        AnneeUniversitaire annee = anneeRepository.findById(request.getAnneeUniversitaireId())
                .orElseThrow(() -> erreur(HttpStatus.BAD_REQUEST, "Année universitaire introuvable."));
        if (request.getDateDebut().isBefore(annee.getDateDebut()) || request.getDateFin().isAfter(annee.getDateFin())) {
            throw erreur(HttpStatus.BAD_REQUEST, "Les dates doivent être comprises dans l'année universitaire choisie.");
        }
        ReservationRecurrente recurrente = new ReservationRecurrente();
        recurrente.setDateDebut(request.getDateDebut());
        recurrente.setDateFin(request.getDateFin());
        recurrente.setFrequence(frequence);
        recurrente.setJours(jours.stream().map(Enum::name).collect(Collectors.joining(",")));
        recurrente.setHeureDebut(request.getHeureDebut());
        recurrente.setHeureFin(request.getHeureFin());
        recurrente.setAnneeUniversitaire(annee);
        LocalDate date = request.getDateDebut();
        while (!date.isAfter(request.getDateFin())) {
            boolean jourChoisi = frequence.equals("QUOTIDIENNE") || jours.contains(date.getDayOfWeek());
            boolean semaineChoisie = !frequence.equals("BIHEBDOMADAIRE")
                    || (ChronoUnit.WEEKS.between(request.getDateDebut().with(DayOfWeek.MONDAY),
                    date.with(DayOfWeek.MONDAY)) % 2 == 0);
            if (jourChoisi && semaineChoisie) {
                OccurrenceReservation occurrence = new OccurrenceReservation();
                occurrence.setDate(date);
                occurrence.setHeureDebut(request.getHeureDebut());
                occurrence.setHeureFin(request.getHeureFin());
                occurrence.setStatut(StatutReservation.EN_ATTENTE);
                occurrence.setReservationRecurrente(recurrente);
                recurrente.getOccurrences().add(occurrence);
            }
            date = date.plusDays(1);
        }
        return recurrente;
    }

    private void appliquerRelationsEtVerifier(Salle salle, Utilisateur demandeur, ReservationRequest request,
                                               Reservation reservation) {
        boolean activiteClub = request.getTypeActivite() == com.example.campusflow.enums.TypeActivite.ACTIVITE_CLUB;
        if (activiteClub && (demandeur.getRole() != Role.ETUDIANT || request.getClubId() == null)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Une activité de club doit être demandée par son président avec un club sélectionné.");
        }
        if (!activiteClub && request.getClubId() != null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Un club ne peut être associé qu’à une activité de club.");
        }
        List<Long> equipementIds = request.getEquipementIds() == null ? List.of() : request.getEquipementIds();
        Set<Long> disponibles = salle.getEquipementListe().stream().map(Equipement::getId).collect(Collectors.toSet());
        if (!disponibles.containsAll(equipementIds)) {
            throw erreur(HttpStatus.BAD_REQUEST, "La salle ne possède pas tous les équipements demandés.");
        }
        List<Equipement> equipements = equipementRepository.findAllById(equipementIds);
        if (equipements.size() != equipementIds.stream().distinct().count()) {
            throw erreur(HttpStatus.BAD_REQUEST, "Un équipement demandé est introuvable.");
        }
        reservation.setEquipements(equipements);

        List<Long> classeIds = request.getClasseIds() == null ? List.of() : request.getClasseIds();
        List<Classe> classes = classeRepository.findAllById(classeIds);
        if (classes.size() != classeIds.stream().distinct().count()) {
            throw erreur(HttpStatus.BAD_REQUEST, "Une classe demandée est introuvable.");
        }
        if (demandeur instanceof Etudiant etudiant) {
            Set<Long> classesAutorisées = etudiant.getClasses().stream().map(Classe::getId).collect(Collectors.toSet());
            if (!classesAutorisées.containsAll(classeIds)) {
                throw erreur(HttpStatus.FORBIDDEN, "Vous ne pouvez associer que vos classes.");
            }
        }
        reservation.setClasses(classes);

        if (request.getClubId() != null) {
            ClubAssociation club = clubRepository.findById(request.getClubId())
                    .orElseThrow(() -> erreur(HttpStatus.BAD_REQUEST, "Club ou association introuvable."));
            if (!Boolean.TRUE.equals(club.getActif())) {
                throw erreur(HttpStatus.CONFLICT, "Ce club est inactif et ne peut pas réserver de salle.");
            }
            if (!(demandeur instanceof Etudiant etudiant) || club.getPresident() == null
                    || !club.getPresident().getId().equals(etudiant.getId())) {
                throw erreur(HttpStatus.FORBIDDEN, "Seul le président étudiant peut effectuer une réservation au nom du club.");
            }
            reservation.setClub(club);
        }
    }

    private List<PlageDemandee> plages(Reservation reservation) {
        if (reservation instanceof ReservationPonctuelle p) {
            return List.of(new PlageDemandee(p.getDate(), p.getHeureDebut(), p.getHeureFin()));
        }
        if (reservation instanceof ReservationRecurrente r) {
            return r.getOccurrences().stream()
                .filter(o -> o.getStatut() != StatutReservation.ANNULEE
                    && o.getStatut() != StatutReservation.REFUSEE)
                .map(o -> new PlageDemandee(o.getDate(), o.getHeureDebut(), o.getHeureFin())).toList();
        }
        return List.of();
    }

    private void verifierMotifEtHoraires(LocalTime debut, LocalTime fin, String motif) {
        if (debut == null || fin == null || motif == null || motif.isBlank()) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le motif et les horaires sont obligatoires.");
        }
        if (debut.isBefore(OUVERTURE) || fin.isAfter(FERMETURE) || !debut.isBefore(fin)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Les réservations sont autorisées de 08:00 à 18:00 avec un début antérieur à la fin.");
        }
    }

    private void verifierDelai(LocalDateTime debut) {
        if (debut.isBefore(LocalDateTime.now().plusHours(DELAI_MINIMUM_HEURES))) {
            throw erreur(HttpStatus.BAD_REQUEST, "Toute réservation doit être demandée au moins 48 heures avant son début.");
        }
    }

    private void verifierRoleDemandeur(Utilisateur utilisateur) {
        if (utilisateur == null || (utilisateur.getRole() != Role.ETUDIANT && utilisateur.getRole() != Role.PROF)) {
            throw erreur(HttpStatus.FORBIDDEN, "Seuls les étudiants et enseignants peuvent demander une réservation.");
        }
    }

    private void verifierActivite(Utilisateur utilisateur, com.example.campusflow.enums.TypeActivite activite) {
        if (activite == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Le type d'activité est obligatoire.");
        }
        if (utilisateur.getRole() == Role.PROF && !ACTIVITES_PROF.contains(activite)) {
            throw erreur(HttpStatus.FORBIDDEN,
                "Ce type d'activité n'est pas autorisé pour un enseignant.");
        }
        if (utilisateur.getRole() == Role.ETUDIANT && !ACTIVITES_ETUDIANT.contains(activite)) {
            throw erreur(HttpStatus.FORBIDDEN,
                "Ce type d'activité n'est pas autorisé pour un étudiant.");
        }
    }

    private void verifierAdmin(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getRole() != Role.ADMIN) {
            throw erreur(HttpStatus.FORBIDDEN, "Une décision administrative est requise.");
        }
    }

    private String normaliserPortee(String raw, Long occurrenceId) {
        if (raw == null || raw.isBlank()) {
            return occurrenceId == null ? PORTEE_TOUTES : PORTEE_UNIQUE;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "TOUTES", "TOUS", "ALL" -> PORTEE_TOUTES;
            case "UNIQUE", "SINGLE", "OCCURRENCE" -> PORTEE_UNIQUE;
            case "FUTURES", "FUTURE", "SUIVANTES" -> PORTEE_FUTURES;
            default -> throw erreur(HttpStatus.BAD_REQUEST, "Portée d'annulation invalide.");
        };
    }

    private void verifierCibleAnnulation(Reservation reservation, Long occurrenceId, String portee) {
        if (PORTEE_TOUTES.equals(portee)) {
            if (occurrenceId != null) {
                throw erreur(HttpStatus.BAD_REQUEST, "Une occurrence ne peut pas être précisée pour une annulation globale.");
            }
            return;
        }
        if (!(reservation instanceof ReservationRecurrente)) {
            throw erreur(HttpStatus.BAD_REQUEST, "Cette réservation est ponctuelle.");
        }
        if (occurrenceId == null) {
            throw erreur(HttpStatus.BAD_REQUEST, "Sélectionnez une occurrence pour cette annulation.");
        }
        OccurrenceReservation occurrence = trouverOccurrence(reservation, occurrenceId);
        if (occurrence == null) {
            throw erreur(HttpStatus.NOT_FOUND, "Occurrence introuvable pour cette réservation.");
        }
        if (!estActive(occurrence.getStatut())) {
            throw erreur(HttpStatus.CONFLICT, "Cette occurrence ne peut plus être annulée.");
        }
    }

    private void appliquerAnnulation(Reservation reservation, Long occurrenceId, String portee) {
        if (!(reservation instanceof ReservationRecurrente recurrente)) {
            reservation.setStatut(StatutReservation.ANNULEE);
            return;
        }
        if (PORTEE_TOUTES.equals(portee)) {
            recurrente.getOccurrences().stream()
                .filter(occurrence -> estActive(occurrence.getStatut()))
                .forEach(occurrence -> occurrence.setStatut(StatutReservation.ANNULEE));
            recalculerStatutParent(recurrente);
            return;
        }
        OccurrenceReservation cible = trouverOccurrence(reservation, occurrenceId);
        if (cible == null) {
            throw erreur(HttpStatus.NOT_FOUND, "Occurrence introuvable pour cette réservation.");
        }
        if (PORTEE_UNIQUE.equals(portee)) {
            cible.setStatut(StatutReservation.ANNULEE);
        } else {
            recurrente.getOccurrences().stream()
                .filter(occurrence -> !occurrence.getDate().isBefore(cible.getDate()))
                .filter(occurrence -> estActive(occurrence.getStatut()))
                .forEach(occurrence -> occurrence.setStatut(StatutReservation.ANNULEE));
        }
        recalculerStatutParent(recurrente);
    }

    private void recalculerStatutParent(ReservationRecurrente recurrente) {
        if (recurrente.getOccurrences().stream().anyMatch(occurrence -> estActive(occurrence.getStatut()))) {
            return;
        }
        boolean termine = recurrente.getOccurrences().stream()
            .anyMatch(occurrence -> occurrence.getStatut() == StatutReservation.TERMINEE);
        recurrente.setStatut(termine ? StatutReservation.TERMINEE : StatutReservation.ANNULEE);
    }

    private boolean estActive(StatutReservation statut) {
        return statut == StatutReservation.EN_ATTENTE || statut == StatutReservation.ACCEPTEE;
    }

    private OccurrenceReservation trouverOccurrence(Reservation reservation, Long occurrenceId) {
        if (occurrenceId == null || !(reservation instanceof ReservationRecurrente recurrente)) {
            return null;
        }
        return recurrente.getOccurrences().stream()
            .filter(occurrence -> occurrenceId.equals(occurrence.getId()))
            .findFirst().orElse(null);
    }

    private String encoderDemandeAnnulation(Long occurrenceId, String portee) {
        return "DEMANDE_EN_ATTENTE;OCCURRENCE=" + (occurrenceId == null ? "TOUTES" : occurrenceId)
            + ";PORTEE=" + portee;
    }

    private DemandeAnnulationPortee decoderDemandeAnnulation(String valeur) {
        if (valeur == null || !valeur.startsWith("DEMANDE_EN_ATTENTE")) {
            return new DemandeAnnulationPortee(null, PORTEE_TOUTES);
        }
        Long occurrenceId = null;
        String portee = PORTEE_TOUTES;
        for (String partie : valeur.split(";")) {
            if (partie.startsWith("OCCURRENCE=")) {
                String valeurId = partie.substring("OCCURRENCE=".length());
                if (!"TOUTES".equalsIgnoreCase(valeurId)) {
                    try {
                        occurrenceId = Long.parseLong(valeurId);
                    } catch (NumberFormatException ignored) {
                        occurrenceId = null;
                    }
                }
            } else if (partie.startsWith("PORTEE=")) {
                String valeurPortee = partie.substring("PORTEE=".length()).toUpperCase(Locale.ROOT);
                if (PORTEE_UNIQUE.equals(valeurPortee) || PORTEE_FUTURES.equals(valeurPortee)
                    || PORTEE_TOUTES.equals(valeurPortee)) {
                    portee = valeurPortee;
                }
            }
        }
        return new DemandeAnnulationPortee(occurrenceId, portee);
    }

    private boolean estDemandeEnAttente(Historique historique) {
        return historique.getNouvelleValeur() != null
            && historique.getNouvelleValeur().startsWith("DEMANDE_EN_ATTENTE");
    }

    private String detailPortee(Long occurrenceId, String portee) {
        if (PORTEE_TOUTES.equals(portee)) {
            return "";
        }
        return ";OCCURRENCE=" + (occurrenceId == null ? "TOUTES" : occurrenceId) + ";PORTEE=" + portee;
    }

    private void notifierNouvelleDemande(Reservation reservation) {
        notificationService.notifierAdmins(
            "Nouvelle demande de réservation",
            "Une nouvelle demande " + reference(reservation) + " a été soumise par "
                + nomUtilisateur(reservation.getUtilisateur()) + " pour " + reservation.getSalle().getNom()
                + " (" + periode(reservation) + ").",
            "RESERVATION_CREEE", "RESERVATION", reservation.getId(),
            "RESERVATION_CREEE:" + reservation.getId());
    }

    private void notifierAcceptation(Reservation reservation) {
        notificationService.notifier(reservation.getUtilisateur(), "Réservation acceptée",
            "Votre demande " + reference(reservation) + " pour " + reservation.getSalle().getNom()
                + " (" + periode(reservation) + ") a été acceptée.",
            "RESERVATION_ACCEPTEE", "RESERVATION", reservation.getId(),
            "RESERVATION_ACCEPTEE:" + reservation.getId() + ":USER:" + reservation.getUtilisateur().getId());

        if (reservation.getTypeActivite() == null
            || !ACTIVITES_NOTIFICATION_CLASSE.contains(reservation.getTypeActivite())
            || reservation.getClasses().isEmpty()) {
            return;
        }
        List<Long> classeIds = reservation.getClasses().stream().map(Classe::getId).toList();
        for (Etudiant representant : etudiantRepository.findRepresentantsActifs(classeIds)) {
            if (representant.getId().equals(reservation.getUtilisateur().getId())) {
                continue;
            }
            notificationService.notifier(representant, "Réservation pédagogique confirmée",
                "La réservation " + reference(reservation) + " de "
                    + nomUtilisateur(reservation.getUtilisateur()) + " pour " + reservation.getSalle().getNom()
                    + " (" + periode(reservation) + ") a été acceptée pour votre classe.",
                "RESERVATION_PEDAGOGIQUE_ACCEPTEE", "RESERVATION", reservation.getId(),
                "RESERVATION_ACCEPTEE:" + reservation.getId() + ":REP:" + representant.getId());
        }
    }

    private void notifierRefus(Reservation reservation, String motif) {
        notificationService.notifier(reservation.getUtilisateur(), "Réservation refusée",
            "Votre demande " + reference(reservation) + " a été refusée. Motif : " + motif,
            "RESERVATION_REFUSEE", "RESERVATION", reservation.getId(),
            "RESERVATION_REFUSEE:" + reservation.getId() + ":USER:" + reservation.getUtilisateur().getId());
    }

    private void notifierAnnulationDemande(Reservation reservation, Long historiqueId, Long occurrenceId,
                                           String portee, boolean confirmee) {
        String porteeText = PORTEE_TOUTES.equals(portee) ? "toute la réservation"
            : PORTEE_UNIQUE.equals(portee) ? "une occurrence" : "les occurrences futures";
        notificationService.notifierAdmins(
            confirmee ? "Demande d'annulation d'une réservation" : "Demande de réservation annulée",
            nomUtilisateur(reservation.getUtilisateur()) + " a "
                + (confirmee ? "demandé l'annulation de " : "annulé ") + reference(reservation)
                + " (" + porteeText + ") pour " + reservation.getSalle().getNom() + ".",
            confirmee ? "RESERVATION_ANNULATION_DEMANDEE" : "RESERVATION_ANNULEE",
            "RESERVATION", reservation.getId(),
            (confirmee ? "RESERVATION_ANNULATION_DEMANDEE:" : "RESERVATION_ANNULEE:")
                + historiqueId + (occurrenceId == null ? "" : ":" + occurrenceId));
    }

    private void notifierDecisionAnnulation(Reservation reservation, Long demandeId, boolean acceptee, String motif) {
        String contenu = acceptee
            ? "Votre demande d'annulation pour " + reference(reservation) + " a été acceptée."
            : "Votre demande d'annulation pour " + reference(reservation) + " a été refusée. Motif : "
                + (motif == null ? "" : motif.trim());
        notificationService.notifier(reservation.getUtilisateur(),
            acceptee ? "Annulation acceptée" : "Annulation refusée", contenu,
            acceptee ? "RESERVATION_ANNULATION_ACCEPTEE" : "RESERVATION_ANNULATION_REFUSEE",
            "RESERVATION", reservation.getId(),
            "RESERVATION_ANNULATION_DECISION:" + demandeId + ":USER:" + reservation.getUtilisateur().getId());
    }

    private String nomUtilisateur(Utilisateur utilisateur) {
        return utilisateur.getPrenom() + " " + utilisateur.getNom();
    }

    private String periode(Reservation reservation) {
        if (reservation instanceof ReservationPonctuelle ponctuelle) {
            return ponctuelle.getDate() + " " + ponctuelle.getHeureDebut() + "-" + ponctuelle.getHeureFin();
        }
        if (reservation instanceof ReservationRecurrente recurrente) {
            return recurrente.getDateDebut() + " → " + recurrente.getDateFin() + " "
                + recurrente.getHeureDebut() + "-" + recurrente.getHeureFin();
        }
        return "";
    }

    private void mettreAJourStatutOccurrences(Reservation reservation, StatutReservation statut) {
        if (reservation instanceof ReservationRecurrente recurrente) {
            recurrente.getOccurrences().stream()
                .filter(occurrence -> occurrence.getStatut() == StatutReservation.EN_ATTENTE)
                .forEach(occurrence -> occurrence.setStatut(statut));
        }
    }

    private Reservation charger(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> erreur(HttpStatus.NOT_FOUND, "Réservation introuvable."));
    }

    private ReservationDto toDto(Reservation reservation) {
        LocalDate date = null, dateDebut = null, dateFin = null;
        LocalTime heureDebut = null, heureFin = null;
        String frequence = null;
        List<String> jours = List.of();
        List<OccurrenceReservationDto> occurrences = List.of();
        if (reservation instanceof ReservationPonctuelle p) {
            date = p.getDate(); heureDebut = p.getHeureDebut(); heureFin = p.getHeureFin();
        } else if (reservation instanceof ReservationRecurrente r) {
            dateDebut = r.getDateDebut(); dateFin = r.getDateFin(); heureDebut = r.getHeureDebut();
            heureFin = r.getHeureFin(); frequence = r.getFrequence();
            jours = r.getJours() == null || r.getJours().isBlank() ? List.of() : List.of(r.getJours().split(","));
            occurrences = r.getOccurrences().stream().map(o -> new OccurrenceReservationDto(o.getId(), o.getDate(),
                    o.getHeureDebut(), o.getHeureFin(), o.getStatut())).toList();
        }
        return new ReservationDto(reservation.getId(), reference(reservation), reservation.getMotif(),
                reservation.getNombreParticipants(), reservation.getDateCreation(), reservation.getStatut(),
                reservation.getTypeActivite(), reservation.getTypeReservation(), reservation.getMotifRefus(),
                reservation.getUtilisateur().getId(), reservation.getUtilisateur().getPrenom() + " " + reservation.getUtilisateur().getNom(),
                reservation.getSalle().getId(), reservation.getSalle().getNom(), date, dateDebut, dateFin,
                heureDebut, heureFin, frequence, jours, reservation.getClub() == null ? null : reservation.getClub().getId(),
                reservation.getClub() == null ? null : reservation.getClub().getNom(),
                reservation.getEquipements().stream().map(Equipement::getId).toList(),
                reservation.getClasses().stream().map(Classe::getId).toList(), occurrences);
    }

    private String reference(Reservation reservation) {
        return reservation.getId() == null ? null : "RES-" + reservation.getId();
    }

    private int priorite(Reservation reservation) {
        if (reservation.getUtilisateur().getRole() == Role.PROF) {
            return reservation.getTypeActivite() == com.example.campusflow.enums.TypeActivite.EXAMEN
                    || reservation.getTypeActivite() == com.example.campusflow.enums.TypeActivite.COURS_RATTRAPAGE
                    || reservation.getTypeActivite() == com.example.campusflow.enums.TypeActivite.SEANCE_REMPLACEMENT ? 0 : 1;
        }
        return 2;
    }

    private LocalDate premiereDate(Reservation r) {
        return r instanceof ReservationPonctuelle p ? p.getDate()
                : r instanceof ReservationRecurrente recurrence ? recurrence.getDateDebut() : null;
    }

    private LocalDate derniereDate(Reservation r) {
        return r instanceof ReservationPonctuelle p ? p.getDate()
                : r instanceof ReservationRecurrente recurrence ? recurrence.getDateFin() : null;
    }

    private List<DayOfWeek> normaliserJours(List<String> entrees) {
        if (entrees == null) return List.of();
        List<DayOfWeek> jours = new ArrayList<>();
        for (String entree : entrees) {
            String normalized = entree.trim().toUpperCase(Locale.ROOT);
            DayOfWeek day = switch (normalized) {
                case "LUNDI", "LUN", "MONDAY", "MON" -> DayOfWeek.MONDAY;
                case "MARDI", "MAR", "TUESDAY", "TUE" -> DayOfWeek.TUESDAY;
                case "MERCREDI", "MER", "WEDNESDAY", "WED" -> DayOfWeek.WEDNESDAY;
                case "JEUDI", "JEU", "THURSDAY", "THU" -> DayOfWeek.THURSDAY;
                case "VENDREDI", "VEN", "FRIDAY", "FRI" -> DayOfWeek.FRIDAY;
                case "SAMEDI", "SAM", "SATURDAY", "SAT" -> DayOfWeek.SATURDAY;
                case "DIMANCHE", "DIM", "SUNDAY", "SUN" -> DayOfWeek.SUNDAY;
                default -> throw erreur(HttpStatus.BAD_REQUEST, "Jour de récurrence invalide : " + entree);
            };
            if (!jours.contains(day)) jours.add(day);
        }
        return jours;
    }

    private String normaliserFrequence(String raw) {
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "DAILY", "QUOTIDIEN", "QUOTIDIENNE" -> "QUOTIDIENNE";
            case "WEEKLY", "HEBDOMADAIRE", "HEBDOMADAIREMENT" -> "HEBDOMADAIRE";
            case "BIWEEKLY", "BIHEBDOMADAIRE" -> "BIHEBDOMADAIRE";
            default -> throw erreur(HttpStatus.BAD_REQUEST, "Fréquence non prise en charge : " + raw);
        };
    }

    private Historique enregistrerHistorique(Utilisateur utilisateur, String action, String ancienne, String nouvelle) {
        Historique historique = new Historique();
        historique.setAction(action);
        historique.setAncienneValeur(ancienne);
        historique.setNouvelleValeur(nouvelle);
        historique.setDateAction(LocalDateTime.now());
        historique.setUtilisateur(utilisateur);
        return historiqueRepository.save(historique);
    }

    private Long idDepuisAction(String action) {
        return Long.parseLong(action.substring(PREFIX_ANNULATION.length()));
    }

    private boolean conflitosVazios(List<String> conflits) { return !conflits.isEmpty(); }

    private ResponseStatusException erreur(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    private record PlageDemandee(LocalDate date, LocalTime debut, LocalTime fin) { }

    private record DemandeAnnulationPortee(Long occurrenceId, String portee) { }
}
