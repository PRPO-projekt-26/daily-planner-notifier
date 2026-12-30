
package si.skupina7.cdi;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.ws.rs.WebApplicationException;
import si.skupina7.cdi.client.PlannerClient;
import si.skupina7.cdi.exceptions.UpstreamServiceException;
import si.skupina7.cdi.exceptions.UserNotFoundException;
import si.skupina7.cdi.model.DailySummary;
import si.skupina7.cdi.model.Reminder;
import si.skupina7.cdi.model.ScheduleEvent;
import si.skupina7.cdi.model.UserInfo;
import si.skupina7.cdi.model.Weather;

@ExtendWith(MockitoExtension.class)
public class SummaryServiceImplTest {

    // Constants for test data
    private static final LocalDate DATE = LocalDate.of(2026, 5, 18);
    private static final String USER = "user-1";
    private static final String EMAIL = "user@example.com";

    // Example summary with no weather, events or reminders, reused across tests
    private final DailySummary emptySummary = summary(null, List.of(), List.of());

    // Mocks for PlannerClient and Mailer, injected into the service under test
    @Mock
    PlannerClient plannerClient;

    @Mock
    Mailer mailer;

    @InjectMocks
    SummaryServiceImpl service;


    // =========================================== GENERATE SUMMARY ================================================================

    /**
     * Generates a daily summary for the given user and date without sending an email.
     * Used both by the preview endpoint (GET /summary) and internally by generateAndSendSummary.
     * Throws UserNotFoundException if the user ID is null, blank, or not found in the daily-planner service.
     * Throws UpstreamServiceException if the daily-planner service is unreachable or returns an unexpected error.
     * Returns the DailySummary object fetched from the daily-planner service.
     */
    @Test
    void testGenerateSummary() {
        // when the plannerClient is called with the test user and date, return the empty summary
        when(plannerClient.getDailyOverview(USER, DATE)).thenReturn(emptySummary);

        // call the method under test
        DailySummary result = service.generateSummary(USER, DATE);

        // verify that the result is the same as the returned summary
        assertSame(emptySummary, result);
        verify(plannerClient).getDailyOverview(USER, DATE); // verify that the plannerClient was called with the correct parameters
        verifyNoInteractions(mailer);   // verify that the mailer was not called, since this method does not send emails
    }

    /**
     * Throws UserNotFoundException if the user ID is null or blank.
     * Throws UpstreamServiceException if the daily-planner service is unreachable or returns an unexpected error.
     */
    @Test
    void testGenerateSummaryNullUserId() {
        // verify that calling generateSummary with a null user ID throws UserNotFoundException
        assertThrows(UserNotFoundException.class, () -> service.generateSummary(null, DATE));

        verifyNoInteractions(plannerClient, mailer); // verify that neither the plannerClient nor the mailer were called, since the method should fail fast on null user ID
    }

    @Test
    void testGenerateSummaryBlankUserId() {
        // verify that calling generateSummary with a blank user ID throws UserNotFoundException
        assertThrows(UserNotFoundException.class, () -> service.generateSummary("   ", DATE));

        verifyNoInteractions(plannerClient, mailer);
    }

    @Test
    void testGenerateSummaryUserNotFound() {
        // simulate the plannerClient throwing a 404 WebApplicationException when the user is not found
        when(plannerClient.getDailyOverview(USER, DATE)).thenThrow(new WebApplicationException(404));

        UserNotFoundException e = assertThrows(UserNotFoundException.class,
                () -> service.generateSummary(USER, DATE));

        assertEquals("User with ID user-1 not found.", e.getMessage());
    }

    @Test
    void testGenerateSummaryUpstreamHttpError() {
        // simulate the plannerClient throwing a 500 WebApplicationException to test how the service handles upstream HTTP errors
        when(plannerClient.getDailyOverview(USER, DATE)).thenThrow(new WebApplicationException(500));

        UpstreamServiceException e = assertThrows(UpstreamServiceException.class,
                () -> service.generateSummary(USER, DATE));

        assertEquals("Planner service returned HTTP 500", e.getMessage());
    }

    @Test
    void testGenerateSummaryServiceUnreachable() {
        // simulate the plannerClient throwing a RuntimeException to test how the service handles service unreachability
        RuntimeException cause = new RuntimeException("Connection refused");
        when(plannerClient.getDailyOverview(USER, DATE)).thenThrow(cause);

        UpstreamServiceException e = assertThrows(UpstreamServiceException.class,
                () -> service.generateSummary(USER, DATE));

        assertEquals("Failed to reach daily-planner service", e.getMessage());
        assertSame(cause, e.getCause());
    }

    // ===========================================================================================================================================


    // ================================== GENERATE AND SEND SUMMARY ==========================================================================

    /**
     * Test case for generating and sending a daily summary.
     */
    @Test
    void testGenerateAndSendSummary() {
        UserInfo otherUser = user("user-2", "other@example.com");
        UserInfo user = user(USER, EMAIL);

        when(plannerClient.getDailyOverview(USER, DATE)).thenReturn(emptySummary);
        when(plannerClient.getAllUsers()).thenReturn(List.of(otherUser, user));

        DailySummary result = service.generateAndSendSummary(USER, DATE);

        assertSame(emptySummary, result);

        Mail mail = sentMail();
        assertEquals(List.of(EMAIL), mail.getTo());
        assertEquals("Your Daily Summary for 2026-05-18", mail.getSubject());
        assertTrue(mail.getText().contains("Daily Summary for 2026-05-18"));
    }

    // Test cases for email body formatting based on different summary contents
    @Test
    void testEmailBodyEmptyScheduleAndRemindersWithoutWeather() {
        // sendAndGetBody returns the email body for the given summary
        String body = sendAndGetBody(emptySummary);

        assertFalse(body.contains("WEATHER"));
        assertTrue(body.contains("No events scheduled for today."));
        assertTrue(body.contains("No reminders for today."));
    }

    @Test
    void testEmailBodyNullScheduleAndReminders() {
        // verify that null schedule and reminder lists are handled correctly
        String body = sendAndGetBody(summary(null, null, null));

        assertTrue(body.contains("No events scheduled for today."));
        assertTrue(body.contains("No reminders for today."));
    }

    @Test
    void testEmailBodyWithWeather() {
        Weather weather = new Weather(
                "Ljubljana",
                20.4,
                24.6,
                17.9,
                "Test rain",
                "Test skies",
                "Test description"
        );

        String body = sendAndGetBody(summary(weather, List.of(), List.of()));

        assertTrue(body.contains("WEATHER (Ljubljana)"));
        assertTrue(body.contains(String.format("Now: %.1f°C (min %.1f°C / max %.1f°C)",
                20.4, 17.9, 24.6)));
        assertTrue(body.contains("Cloud cover: Test skies"));
        assertTrue(body.contains("Precipitation: Test rain"));
        assertTrue(body.contains("Conditions: Test description"));
    }

    // Test case for generating and sending a summary when the weather description is blank
    @Test
    void testEmailBodyWeatherWithBlankDescription() {
        Weather weather = new Weather(
                "Ljubljana",
                20.4,
                24.6,
                17.9,
                "Test rain",
                "Test skies",
                " "
        );

        String body = sendAndGetBody(summary(weather, List.of(), List.of()));

        assertTrue(body.contains("WEATHER"));
        assertFalse(body.contains("Conditions:"));
    }

    // Test case for generating and sending a summary with events and reminders
    @Test
    void testEmailBodyWithEventsAndReminders() {
        ScheduleEvent event = new ScheduleEvent(
                "event-1",
                "Lecture",
                "Room P1",
                OffsetDateTime.parse("2026-05-18T09:00:00+02:00"),
                OffsetDateTime.parse("2026-05-18T10:30:00+02:00"),
                ScheduleEvent.EventSource.IMPORTED_SCHEDULE
        );

        Reminder reminder = new Reminder(
                "reminder-1",
                "Submit homework",
                OffsetDateTime.parse("2026-05-18T12:15:00+02:00")
        );

        String body = sendAndGetBody(summary(null, List.of(event), List.of(reminder)));

        assertTrue(body.contains("- 09:00–10:30  Lecture"));
        assertTrue(body.contains("Room P1"));
        assertTrue(body.contains("- [12:15] Submit homework"));
    }

    // Test case for generating and sending a summary when event times and reminder due date are missing
    @Test
    void testEmailBodyMissingTimes() {
        ScheduleEvent event = new ScheduleEvent(
                "event-1",
                "Lecture",
                null,
                null,
                null,
                ScheduleEvent.EventSource.IMPORTED_SCHEDULE
        );

        Reminder reminder = new Reminder(
                "reminder-1",
                "Submit homework",
                null
        );

        String body = sendAndGetBody(summary(null, List.of(event), List.of(reminder)));

        assertTrue(body.contains("- ??:??–??:??  Lecture"));
        assertTrue(body.contains("- [] Submit homework"));
    }

    // Test case for generating and sending a summary when the user is not found in the daily-planner service
    @Test
    void testGenerateAndSendSummaryEmailNotFound() {
        when(plannerClient.getDailyOverview(USER, DATE)).thenReturn(emptySummary);
        when(plannerClient.getAllUsers()).thenReturn(List.of());

        UpstreamServiceException e = assertThrows(UpstreamServiceException.class,
                () -> service.generateAndSendSummary(USER, DATE));

        assertEquals("Failed to reach daily-planner service", e.getMessage());
        assertEquals("User with ID user-1 not found.", e.getCause().getMessage());
        verifyNoInteractions(mailer);
    }

    // Test case for generating and sending a summary when the user lookup returns a 404 error
    @Test
    void testGenerateAndSendSummaryUserLookupReturns404() {
        when(plannerClient.getDailyOverview(USER, DATE)).thenReturn(emptySummary);
        when(plannerClient.getAllUsers()).thenThrow(new WebApplicationException(404));

        assertThrows(UserNotFoundException.class, () -> service.generateAndSendSummary(USER, DATE));

        verifyNoInteractions(mailer);
    }

    // Test case for generating and sending a summary when the user lookup returns a 500 error
    @Test
    void testGenerateAndSendSummaryUserLookupHttpError() {
        when(plannerClient.getDailyOverview(USER, DATE)).thenReturn(emptySummary);
        when(plannerClient.getAllUsers()).thenThrow(new WebApplicationException(500));

        UpstreamServiceException e = assertThrows(UpstreamServiceException.class,
                () -> service.generateAndSendSummary(USER, DATE));

        assertEquals("Failed to fetch email for user user-1", e.getMessage());
        verifyNoInteractions(mailer);
    }

    // ===========================================================================================================================================


    // ========================================== HELPERS ==============================================================================

    /**
     * Creates a new DailySummary instance.
     * @param weather the weather for the day
     * @param schedule the user's schedule
     * @param reminders the user's reminders
     * @return a new DailySummary instance
     */
    private static DailySummary summary(Weather weather,
                                        List<ScheduleEvent> schedule,
                                        List<Reminder> reminders) {
        return new DailySummary(USER, DATE, schedule, reminders, weather);
    }

    /**
     * Creates a new UserInfo instance.
     * @param id the user's ID
     * @param email the user's email
     * @return a new UserInfo instance
     */
    private UserInfo user(String id, String email) {
        UserInfo user = new UserInfo();
        user.id = id;
        user.email = email;
        return user;
    }

    /**
     * Sends a daily summary and returns the body of the sent email.
     * @param summary the daily summary to send
     * @return the body of the sent email
     */
    private String sendAndGetBody(DailySummary summary) {
        UserInfo user = user(USER, EMAIL);

        when(plannerClient.getDailyOverview(USER, DATE)).thenReturn(summary);
        when(plannerClient.getAllUsers()).thenReturn(List.of(user));

        service.generateAndSendSummary(USER, DATE);

        return sentMail().getText();
    }

    /**
     * Returns the last sent email.
     * @return the last sent email
     */
    private Mail sentMail() {
        ArgumentCaptor<Mail> captor = ArgumentCaptor.forClass(Mail.class);
        verify(mailer).send(captor.capture());
        return captor.getValue();
    }
}
