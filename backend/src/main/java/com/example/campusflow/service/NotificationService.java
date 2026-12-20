package com.example.campusflow.service;

import com.example.campusflow.dto.NotificationDto;
import com.example.campusflow.entity.Notification;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.NotificationRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final EmailService emailService;

    @Transactional
    public void notifier(Utilisateur destinataire, String titre, String contenu, String type,
                         String referenceType, Long referenceId, String codeEvenement) {
        if (destinataire == null || !Boolean.TRUE.equals(destinataire.getActif())
            || codeEvenement == null || codeEvenement.isBlank()
            || notificationRepository.existsByUtilisateurIdAndCodeEvenement(destinataire.getId(), codeEvenement)) {
            return;
        }
        Notification notification = new Notification();
        notification.setTitre(titre);
        notification.setContenu(contenu);
        notification.setType(type);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);
        notification.setCodeEvenement(codeEvenement);
        notification.setDateEnvoi(LocalDateTime.now());
        notification.setLu(false);
        notification.setEmailEnvoye(false);
        notification.setUtilisateur(destinataire);
        Notification saved = notificationRepository.save(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(saved.getId()));
    }

    @Transactional
    public void notifierAdmins(String titre, String contenu, String type, String referenceType,
                               Long referenceId, String codePrefix) {
        for (Utilisateur admin : utilisateurRepository.findByRoleAndActifTrue(Role.ADMIN)) {
            notifier(admin, titre, contenu, type, referenceType, referenceId,
                codePrefix + ":ADMIN:" + admin.getId());
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> lister(Long utilisateurId) {
        return notificationRepository.findByUtilisateurIdOrderByDateEnvoiDesc(utilisateurId).stream()
            .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long compterNonLues(Long utilisateurId) {
        return notificationRepository.countByUtilisateurIdAndLuFalse(utilisateurId);
    }

    @Transactional
    public NotificationDto marquerLue(Long id, Utilisateur utilisateur) {
        Notification notification = notificationRepository.findById(id).orElse(null);
        if (notification == null || !notification.getUtilisateur().getId().equals(utilisateur.getId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Notification introuvable.");
        }
        notification.setLu(true);
        return toDto(notificationRepository.save(notification));
    }

    @Transactional
    public void marquerToutesLues(Utilisateur utilisateur) {
        List<Notification> notifications = notificationRepository.findByUtilisateurIdOrderByDateEnvoiDesc(utilisateur.getId());
        notifications.forEach(notification -> notification.setLu(true));
        notificationRepository.saveAll(notifications);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void envoyerEmailNotification(Long notificationId) {
        Notification notification = notificationRepository.findByIdWithUtilisateur(notificationId)
            .orElse(null);
        if (notification == null || Boolean.TRUE.equals(notification.getEmailEnvoye())) {
            return;
        }
        boolean sent = emailService.envoyer(
            notification.getUtilisateur().getEmail(),
            notification.getTitre() == null || notification.getTitre().isBlank()
                ? "CampusFlow" : notification.getTitre(),
            notification.getContenu());
        if (sent) {
            notification.setEmailEnvoye(true);
            notificationRepository.save(notification);
        }
    }

    private NotificationDto toDto(Notification notification) {
        return new NotificationDto(notification.getId(), notification.getTitre(), notification.getContenu(),
            notification.getType(), notification.getReferenceType(), notification.getReferenceId(),
            notification.getDateEnvoi(), notification.getLu());
    }
}
