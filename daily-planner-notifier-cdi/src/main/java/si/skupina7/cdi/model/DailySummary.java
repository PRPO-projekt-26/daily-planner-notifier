package si.skupina7.cdi.model;

import java.time.LocalDate;
import java.util.List;

public record DailySummary(
        String userId,
        LocalDate date,
        List<ScheduleEvent> schedule,
        List<Reminder> topReminders,
        Weather weather
) {}
