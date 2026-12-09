package com.booking.jms;

import com.booking.config.JmsConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

@Component
public class NotificationMdp {

    private static final Logger log = LoggerFactory.getLogger(NotificationMdp.class);

    @Autowired private JavaMailSender mailSender;
    @Autowired private ObjectMapper objectMapper;

    @Value("${app.notification.recipients:admin@hotel.com}")
    private String[] recipients;

    @Value("${app.notification.from:booking-system@hotel.com}")
    private String from;

    @JmsListener(id = "notificationMdp",
                 destination = JmsConfig.AUDIT_TOPIC,
                 containerFactory = JmsConfig.TOPIC_LISTENER_FACTORY)
    public void onMessage(Message message) {
        AuditMessage audit;
        try {
            audit = AuditMessage.from(message, objectMapper);
        } catch (InvalidAuditMessageException e) {
            log.warn("NotificationMdp: сообщение отклонено: {}", e.getMessage());
            return;
        }

        String subject;
        String text;

        if (audit.is(AuditMessageFields.TYPE_BOOKING, AuditMessageFields.ACTION_CREATE)) {
            subject = "Новое бронирование, id = " + audit.entityId();
            text = "Создано новое бронирование.\n\n" + format(audit.newValues());
        } else if (audit.is(AuditMessageFields.TYPE_BOOKING, AuditMessageFields.ACTION_UPDATE)
                && isCancellation(audit)) {
            subject = "Бронирование id = " + audit.entityId() + " отменено";
            text = "Бронирование отменено.\n\nБыло:\n" + format(audit.oldValues())
                    + "\nСтало:\n" + format(audit.newValues());
        } else if (audit.is(AuditMessageFields.TYPE_CLIENT, AuditMessageFields.ACTION_DELETE)) {
            subject = "Удалён клиент, id = " + audit.entityId();
            text = "Удалён клиент.\n\n" + format(audit.oldValues());
        } else {
            return;
        }

        sendEmail(subject, text + "\nВремя изменения: " + audit.changedAt());
    }

    private boolean isCancellation(AuditMessage audit) {
        Object oldStatus = audit.oldValues().get("status");
        Object newStatus = audit.newValues().get("status");
        return "cancelled".equals(newStatus) && !Objects.equals(oldStatus, newStatus);
    }

    private void sendEmail(String subject, String text) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(recipients);
        mail.setSubject(subject);
        mail.setText(text);
        mailSender.send(mail);
        log.info("NotificationMdp: отправлено письмо \"{}\"", subject);
    }

    private static String format(Map<String, Object> values) {
        StringBuilder sb = new StringBuilder();
        values.forEach((k, v) -> sb.append("  ").append(k).append(": ").append(v).append('\n'));
        return sb.toString();
    }
}
