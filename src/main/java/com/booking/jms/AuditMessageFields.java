package com.booking.jms;

import java.util.Set;

public final class AuditMessageFields {

    public static final String ENTITY_TYPE = "entityType";
    public static final String ENTITY_ID = "entityId";
    public static final String ACTION = "action";
    public static final String OLD_VALUES = "oldValues";
    public static final String NEW_VALUES = "newValues";
    public static final String CHANGED_AT = "changedAt";

    public static final String TYPE_CLIENT = "client";
    public static final String TYPE_BOOKING = "booking";

    public static final String ACTION_CREATE = "create";
    public static final String ACTION_UPDATE = "update";
    public static final String ACTION_DELETE = "delete";

    public static final Set<String> ENTITY_TYPES = Set.of(TYPE_CLIENT, TYPE_BOOKING);
    public static final Set<String> ACTIONS = Set.of(ACTION_CREATE, ACTION_UPDATE, ACTION_DELETE);

    private AuditMessageFields() {
    }
}
