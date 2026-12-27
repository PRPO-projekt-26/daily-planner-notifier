package si.skupina7.api;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.jboss.resteasy.reactive.ResponseStatus;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import si.skupina7.api.model.DailySummary;
import si.skupina7.api.model.Reminder;
import si.skupina7.api.model.ScheduleEvent;
import si.skupina7.api.model.Weather;
import si.skupina7.cdi.SummaryService;


@ApplicationScoped
public class SummaryResource  implements SummaryApi {
    
private final SummaryService service;
 private static final ZoneId LJUBLJANA = ZoneId.of("Europe/Ljubljana");

    @Inject
    public SummaryResource(SummaryService service) {
        this.service = service;
    }


    /**
     * Generates a daily summary for the given user and date, but does not send it. Returns the summary in the response.
     *
     * @param userId User ID (Google sub).
     * @param date Date of the summary. Defaults to today (Europe/Ljubljana).
     * @return Generated summary
     * @return Missing or invalid service key
     * @return User not found
     * @return Source microservice unavailable or returned an error
     */
    @Override
    public DailySummary getDailySummary(String userId, LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now(LJUBLJANA);
        return to_DTO(service.generateSummary(userId, targetDate));
    }

    /**
     * Generates a daily summary for the given user and date, and emails it.
     *
     * @param userId User ID (Google sub).
     * @param date Date of the summary. Defaults to today (Europe/Ljubljana).
     * @return Summary accepted for delivery
     * @return Missing or invalid service key
     * @return User not found
     * @return Source microservice unavailable or returned an error
     */
    @Override
    @ResponseStatus(202)    // Accepted for delivery - since email sending is asynchronous, we don't wait for it to complete before returning.
    public DailySummary sendDailySummary(String userId, LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now(LJUBLJANA);
        return to_DTO(service.generateAndSendSummary(userId, targetDate));
    }



    private static DailySummary to_DTO(si.skupina7.cdi.model.DailySummary summary) {
        if (summary == null) {
            return null;
        }

        List<ScheduleEvent> schedule = new ArrayList<>();
        if (summary.schedule() != null) {
            for (si.skupina7.cdi.model.ScheduleEvent event : summary.schedule()) {
                schedule.add(to_DTO(event));
            }
        }

        List<Reminder> topReminders = new ArrayList<>();
        if (summary.topReminders() != null) {
            for (si.skupina7.cdi.model.Reminder reminder : summary.topReminders()) {
                topReminders.add(to_DTO(reminder));
            }
        }

        return new DailySummary(summary.userId(), summary.date(), schedule, topReminders)
                .weather(to_DTO(summary.weather()));
    }

    private static ScheduleEvent to_DTO(si.skupina7.cdi.model.ScheduleEvent event) {
        return new ScheduleEvent()
                .id(event.id())
                .title(event.title())
                .description(event.description())
                .startTime(event.startTime())
                .endTime(event.endTime())
                .source(event.source() == null
                        ? null
                        : ScheduleEvent.SourceEnum.fromValue(event.source().name()));
    }

    private static Reminder to_DTO(si.skupina7.cdi.model.Reminder reminder) {
        return new Reminder(reminder.id(), reminder.content(), reminder.dueAt());
    }

    private static Weather to_DTO(si.skupina7.cdi.model.Weather weather) {
        if (weather == null) {
            return null;
        }
        return new Weather(
                weather.city(),
                weather.currentTemperature(),
                weather.maximumTemperature(),
                weather.minimumTemperature(),
                weather.precipitation(),
                weather.cloudCover()
        ).description(weather.description());
    }
}





