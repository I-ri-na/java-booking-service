package com.booking.jms;

import com.booking.config.JmsConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.MapMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Map;

@Component
public class AuditMessageProducer {

    private static final Logger log = LoggerFactory.getLogger(AuditMessageProducer.class);

    @Autowired private JmsTemplate jmsTemplate;
    @Autowired private ObjectMapper objectMapper;

    public void send(String entityType, Integer entityId, String action,
                     Map<String, Object> oldValues, Map<String, Object> newValues) {
        String oldJson = toJson(oldValues);
        String newJson = toJson(newValues);
        long changedAt = System.currentTimeMillis();

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    doSend(entityType, entityId, action, oldJson, newJson, changedAt);
                }
            });
        } else {
            doSend(entityType, entityId, action, oldJson, newJson, changedAt);
        }
    }

    private void doSend(String entityType, Integer entityId, String action,
                        String oldJson, String newJson, long changedAt) {
        try {
            jmsTemplate.send(JmsConfig.AUDIT_TOPIC, session -> {
                MapMessage message = session.createMapMessage();
                message.setJMSType(JmsConfig.AUDIT_MESSAGE_TYPE);
                message.setString(AuditMessageFields.ENTITY_TYPE, entityType);
                message.setInt(AuditMessageFields.ENTITY_ID, entityId);
                message.setString(AuditMessageFields.ACTION, action);
                message.setString(AuditMessageFields.OLD_VALUES, oldJson);
                message.setString(AuditMessageFields.NEW_VALUES, newJson);
                message.setLong(AuditMessageFields.CHANGED_AT, changedAt);
                message.setStringProperty(AuditMessageFields.ENTITY_TYPE, entityType);
                message.setStringProperty(AuditMessageFields.ACTION, action);
                return message;
            });
            log.info("Отправлено в {}: {} {} id={}", JmsConfig.AUDIT_TOPIC, action, entityType, entityId);
        } catch (Exception e) {
            log.error("Не удалось отправить сообщение: {} {} id={}", action, entityType, entityId, e);
        }
    }

    private String toJson(Map<String, Object> values) {
        try {
            return objectMapper.writeValueAsString(values != null ? values : Map.of());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось преобразовать значения в JSON", e);
        }
    }
}
