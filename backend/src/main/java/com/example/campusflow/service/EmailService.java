package com.example.campusflow.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean enabled;

    @Value("${app.mail.from:no-reply@campusflow.ma}")
    private String from;

    public boolean envoyer(String destinataire, String sujet, String contenu) {
        if (destinataire == null || destinataire.isBlank()) {
            return false;
        }
        if (!enabled) {
            log.debug("E-mail désactivé ; notification conservée pour {}", destinataire);
            return false;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            log.warn("Aucun transport SMTP configuré ; e-mail non envoyé pour {}", destinataire);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(destinataire);
            message.setSubject(sujet);
            message.setText(contenu);
            sender.send(message);
            return true;
        } catch (Exception exception) {
            log.warn("Échec d'envoi de l'e-mail à {} : {}", destinataire, exception.getMessage());
            return false;
        }
    }
}
