package com.a406.ddib.queue.domain.queue.model.constant;

public class QueueConstants {
    public static final long SCHEDULER_RATE = 1000L; // 1 second
    public static final long MAX_ACTIVE_USERS = 1000L;

    public static final long MAX_ENTRIES_PER_SECOND = 100L;
    public static final long ACTIVE_USER_TIMEOUT = 5L; // 5 minutes

    public static final String SSE_EVENT_NAME = "queue-status";
}
