package si.skupina7.cdi.model;

import java.time.OffsetDateTime;

public record ScheduleEvent(
        String id,
        String title,
        String description,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        EventSource source
) {
    public enum EventSource {
        GOOGLE_CALENDAR,
        IMPORTED_SCHEDULE
    }
}
