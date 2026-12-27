package si.skupina7.cdi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import si.skupina7.cdi.client.PlannerClient;
import si.skupina7.cdi.exceptions.UpstreamServiceException;
import si.skupina7.cdi.exceptions.UserNotFoundException;
import si.skupina7.cdi.model.DailySummary;
import si.skupina7.cdi.model.Reminder;
import si.skupina7.cdi.model.ScheduleEvent;
import si.skupina7.cdi.model.UserInfo;
import si.skupina7.cdi.model.Weather;

/*
 Core business logic for building and emailing daily summaries.
 Fetches user data from the daily-planner microservice via PlannerClient,
 formats it into a readable email, and sends it using Quarkus Mailer.
 */
@ApplicationScoped
public class SummaryServiceImpl implements SummaryService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @Inject
    @RestClient
    PlannerClient plannerClient;

    @Inject
    Mailer mailer;

    /*
     Fetches the user's daily overview from daily-planner without sending an email.
     Used both by the preview endpoint (GET /summary) and internally by generateAndSendSummary.
     */
    @Override
    public DailySummary generateSummary(String userId, LocalDate date) {
        if (userId == null || userId.isBlank()) {
            throw new UserNotFoundException("User ID must not be blank");
        }

        try {
            return plannerClient.getDailyOverview(userId, date);
        } catch (WebApplicationException e) {
            if (e.getResponse().getStatus() == 404) {
                throw new UserNotFoundException("User " + userId + " not found");
            }
            throw new UpstreamServiceException(
                    "Planner service returned HTTP " + e.getResponse().getStatus(), e);
        } catch (Exception e) {
            throw new UpstreamServiceException("Failed to reach daily-planner service", e);
        }
    }

    /*
     Generates the daily summary, looks up the user's email address, and sends the email.
     Used by both the manual trigger endpoint (POST /summary/send) and DailySummaryScheduler.
     */
    @Override
    public DailySummary generateAndSendSummary(String userId, LocalDate date) {
        DailySummary summary = generateSummary(userId, date);
        String recipientEmail = fetchUserEmail(userId);

        String subject = "Your Daily Summary for " + summary.date();
        String body = formatEmailBody(summary);

        mailer.send(Mail.withText(recipientEmail, subject, body));
        return summary;
    }

    // Fetches the user's email address from daily-planner (since DailySummary only stores userId)
    private String fetchUserEmail(String userId) {
        try {
            return findUserEmail(userId);
        } catch (WebApplicationException e) {
            if (e.getResponse().getStatus() == 404) {
                throw new UserNotFoundException("User " + userId + " not found");
            }
            throw new UpstreamServiceException(
                    "Failed to fetch email for user " + userId, e);
        } catch (Exception e) {
            throw new UpstreamServiceException("Failed to reach daily-planner service", e);
        }
    }

    // Builds a plain-text email body from the schedule, reminders, and optional weather
    private String formatEmailBody(DailySummary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("Daily Summary for ").append(summary.date()).append("\n");
        sb.append("========================================\n\n");

        // Weather section (optional: email can still be sent if weather is null)
        Weather weather = summary.weather();
        if (weather != null) {
            sb.append("WEATHER (").append(weather.city()).append(")\n");
            sb.append(String.format("  Now: %.1f°C (min %.1f°C / max %.1f°C)%n",
                    weather.currentTemperature(),
                    weather.minimumTemperature(),
                    weather.maximumTemperature()));
            sb.append("  Cloud cover: ").append(weather.cloudCover()).append("\n");
            sb.append("  Precipitation: ").append(weather.precipitation()).append("\n");
            if (weather.description() != null && !weather.description().isBlank()) {
                sb.append("  Conditions: ").append(weather.description()).append("\n");
            }
            sb.append("\n");
        }

        // Schedule section
        sb.append("SCHEDULE\n");
        if (summary.schedule() == null || summary.schedule().isEmpty()) {
            sb.append("  No events scheduled for today.\n");
        } else {
            for (ScheduleEvent event : summary.schedule()) {
                String start = event.startTime() != null ? event.startTime().format(TIME_FORMAT) : "??:??";
                String end = event.endTime() != null ? event.endTime().format(TIME_FORMAT) : "??:??";
                sb.append("  - ").append(start).append("–").append(end)
                        .append("  ").append(event.title()).append("\n");
                if (event.description() != null && !event.description().isBlank()) {
                    sb.append("      ").append(event.description()).append("\n");
                }
            }
        }
        sb.append("\n");

        // Top reminders section
        sb.append("TOP REMINDERS\n");
        if (summary.topReminders() == null || summary.topReminders().isEmpty()) {
            sb.append("  No reminders for today.\n");
        } else {
            for (Reminder reminder : summary.topReminders()) {
                String due = reminder.dueAt() != null ? reminder.dueAt().format(TIME_FORMAT) : "";
                sb.append("  - [").append(due).append("] ").append(reminder.content()).append("\n");
            }
        }

        return sb.toString();
    }



    // helper method to find the user's email address from the list of users fetched via PlannerClient
    private String findUserEmail(String userId) {
    for (UserInfo user : plannerClient.getAllUsers()) {
        if (userId.equals(user.id)) {
            return user.email;
        }
    }
    throw new UpstreamServiceException("User not found: " + userId);
}

}
