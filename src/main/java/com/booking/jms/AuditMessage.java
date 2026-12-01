package com.booking.jms;

import com.booking.config.JmsConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import jakarta.jms.Message;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

public record AuditMessage(String entityType,
                           int entityId,
                           String action,
                           Map<String, Object> oldValues,
                           Map<String, Object> newValues,
                           LocalDateTime changedAt) {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private static final String[] REQUIRED_FIELDS = {
            AuditMessageFields.ENTITY_TYPE, AuditMessageFields.ENTITY_ID, AuditMessageFields.ACTION,
            AuditMessageFields.OLD_VALUES, AuditMessageFields.NEW_VALUES, AuditMessageFields.CHANGED_AT
    };

    public static AuditMessage from(Message message, ObjectMapper objectMapper) {
        if (!(message instanceof MapMessage map)) {
            throw new InvalidAuditMessageException("ожидался MapMessage");
        }
        try {
            if (!JmsConfig.AUDIT_MESSAGE_TYPE.equals(message.getJMSType())) {
                throw new InvalidAuditMessageException("неверный JMSType: " + message.getJMSType());
            }

            for (String field : REQUIRED_FIELDS) {
                if (!map.itemExists(field)) {
                    throw new InvalidAuditMessageException("нет поля " + field);
                }
            }

            String entityType = map.getString(AuditMessageFields.ENTITY_TYPE);
            if (entityType == null || !AuditMessageFields.ENTITY_TYPES.contains(entityType)) {
                throw new InvalidAuditMessageException("неизвестный тип сущности: " + entityType);
            }

            String action = map.getString(AuditMessageFields.ACTION);
            if (action == null || !AuditMessageFields.ACTIONS.contains(action)) {
                throw new InvalidAuditMessageException("неизвестный тип изменения: " + action);
            }

            int entityId = map.getInt(AuditMessageFields.ENTITY_ID);
            if (entityId <= 0) {
                throw new InvalidAuditMessageException("некорректный entityId: " + entityId);
            }

            Map<String, Object> oldValues = parseJson(map.getString(AuditMessageFields.OLD_VALUES), objectMapper);
            Map<String, Object> newValues = parseJson(map.getString(AuditMessageFields.NEW_VALUES), objectMapper);

            if (AuditMessageFields.ACTION_CREATE.equals(action) && newValues.isEmpty()) {
                throw new InvalidAuditMessageException("create без новых значений");
            }
            if (AuditMessageFields.ACTION_DELETE.equals(action) && oldValues.isEmpty()) {
                throw new InvalidAuditMessageException("delete без старых значений");
            }

            long timestamp = map.getLong(AuditMessageFields.CHANGED_AT);
            if (timestamp <= 0) {
                throw new InvalidAuditMessageException("некорректное время изменения");
            }
            LocalDateTime changedAt = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());

            return new AuditMessage(entityType, entityId, action, oldValues, newValues, changedAt);
        } catch (JMSException | NumberFormatException e) {
            throw new InvalidAuditMessageException("неверный формат поля: " + e.getMessage());
        }
    }

    private static Map<String, Object> parseJson(String json, ObjectMapper objectMapper) {
        if (json == null || json.isBlank()) {
            throw new InvalidAuditMessageException("значения полей не заданы");
        }
        Map<String, Object> values;
        try {
            values = objectMapper.readerFor(MAP_TYPE)
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(json);
        } catch (JsonProcessingException e) {
            throw new InvalidAuditMessageException("ожидался JSON-объект");
        }
        if (values == null) {
            throw new InvalidAuditMessageException("ожидался JSON-объект");
        }
        return values;
    }

    public boolean is(String type, String act) {
        return entityType.equals(type) && action.equals(act);
    }
}
