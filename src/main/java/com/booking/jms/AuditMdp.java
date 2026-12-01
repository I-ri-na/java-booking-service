package com.booking.jms;

import com.booking.config.JmsConfig;
import com.booking.entity.AuditChangeDB;
import com.booking.repository.AuditChangeDBRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class AuditMdp {

    private static final Logger log = LoggerFactory.getLogger(AuditMdp.class);

    @Autowired private AuditChangeDBRepository auditRepository;
    @Autowired private ObjectMapper objectMapper;

    @JmsListener(id = "auditMdp",
                 destination = JmsConfig.AUDIT_TOPIC,
                 containerFactory = JmsConfig.TOPIC_LISTENER_FACTORY)
    public void onMessage(Message message) {
        AuditMessage audit;
        try {
            audit = AuditMessage.from(message, objectMapper);
        } catch (InvalidAuditMessageException e) {
            log.warn("AuditMdp: сообщение отклонено: {}", e.getMessage());
            return;
        }

        AuditChangeDB record = AuditChangeDB.create(audit.entityType(), audit.entityId(), audit.action(),
                audit.oldValues(), audit.newValues());
        record.setChangedAt(audit.changedAt());
        auditRepository.save(record);

        log.info("AuditMdp: записано {} {} id={}", audit.action(), audit.entityType(), audit.entityId());
    }
}
