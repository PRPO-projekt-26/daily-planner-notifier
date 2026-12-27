package si.skupina7.cdi;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import si.skupina7.cdi.client.PlannerClient;
import si.skupina7.cdi.model.UserInfo;

/**
 * Background scheduler that automatically triggers daily summary emails
 * for all registered users every morning.
 */
@ApplicationScoped
public class DailySummaryScheduler {

    /*
    * Logger for DailySummaryScheduler (JBoss Logging - default for quarkus).
    * Because the scheduler runs in the background with no HTTP client or browser
    * to receive responses, logging (INFO, ERROR, etc.) is the primary way to
    * monitor when the job runs, track processed users, and debug any errors.
    */
    private static final Logger LOG = Logger.getLogger(DailySummaryScheduler.class);

    // Used to get the current date in Slovenia's timezone.
    private static final ZoneId LJUBLJANA = ZoneId.of("Europe/Ljubljana");

    private final SummaryService summaryService;
    private final PlannerClient plannerClient;

    // Injects the services needed to fetch users and send their summaries.
    // @RestClient tells Quarkus to inject the REST client implementation
    // that communicates with the daily-planner service over HTTP.
    @Inject
    DailySummaryScheduler(SummaryService summaryService, @RestClient PlannerClient plannerClient) {
        this.summaryService = summaryService;
        this.plannerClient = plannerClient;
    }

    /**
     * Runs automatically on a cron schedule (default: every day at 07:00 Europe/Ljubljana).
     * The schedule can be overridden in application.properties via "notifier.scheduler.cron"
     * or disabled (e.g., set to "off" in %test profile).
     */
    @Scheduled(cron = "${notifier.scheduler.cron:0 0 7 * * ?}", timeZone = "Europe/Ljubljana")
    void sendDailySummaries() {
        LocalDate today = LocalDate.now(LJUBLJANA);
        LOG.infof("Starting scheduled daily summary job for %s", today);

        // Step 1: Fetch all users from the daily-planner microservice
        List<UserInfo> users;
        try {
            users = plannerClient.getAllUsers();
        } catch (Exception e) {
            // If daily-planner is unreachable, log the error and exit gracefully
            LOG.error("Failed to fetch users from daily-planner; aborting scheduled job", e);
            return;
        }

        // Step 2: Generate and email the daily summary for each user
        for (UserInfo user : users) {
            try {
                summaryService.generateAndSendSummary(user.id, today);
            } catch (Exception e) {
                // Fault isolation: log the error and continue so one failing user doesn't block everyone else
                LOG.errorf(e, "Failed to send daily summary for user %s", user.id);
            }
        }
    }
}
