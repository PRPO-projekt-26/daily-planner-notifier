package si.skupina7.cdi.model;

import java.time.OffsetDateTime;

public record Reminder(
        String id,
        String content,
        OffsetDateTime dueAt
) {}
