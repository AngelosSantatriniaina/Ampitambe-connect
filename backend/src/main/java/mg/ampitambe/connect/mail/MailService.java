package mg.ampitambe.connect.mail;

import mg.ampitambe.connect.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Envoi d'e-mails. Si app.mail.enabled=false (développement), le message est seulement écrit dans les logs :
 * rien n'est envoyé. En production l'SMTP est un service externe, configuré par l'administrateur.
 * Un échec d'envoi n'interrompt jamais l'action métier.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final AppProperties props;
    private final ObjectProvider<JavaMailSender> sender;

    public MailService(AppProperties props, ObjectProvider<JavaMailSender> sender) {
        this.props = props;
        this.sender = sender;
    }

    @Async
    public void send(String to, String subject, String body) {
        if (!props.mail().enabled()) {
            log.info("[MAIL désactivé] à={} sujet={}\n{}", to, subject, body);
            return;
        }
        JavaMailSender s = sender.getIfAvailable();
        if (s == null) {
            log.warn("SMTP non configuré : e-mail à {} non envoyé", to);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(props.mail().from());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            s.send(message);
        } catch (RuntimeException e) {
            log.error("Échec d'envoi d'e-mail à {}", to, e);
        }
    }
}
