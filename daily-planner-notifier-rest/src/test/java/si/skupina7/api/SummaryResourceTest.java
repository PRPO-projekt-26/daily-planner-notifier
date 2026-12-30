
package si.skupina7.api;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import si.skupina7.cdi.SummaryService;
import si.skupina7.cdi.exceptions.UserNotFoundException;
import si.skupina7.cdi.model.DailySummary;
import si.skupina7.cdi.model.Reminder;
import si.skupina7.cdi.model.ScheduleEvent;
import si.skupina7.cdi.model.Weather;

@ExtendWith(MockitoExtension.class)
public class SummaryResourceTest {

    // Constants for test data
    private static final LocalDate DATE = LocalDate.of(2026, 5, 18);
    private static final String USER = "user-1";
    private static final ZoneId LJUBLJANA = ZoneId.of("Europe/Ljubljana");

    // Example summary with no weather, events or reminders, reused across tests
    private final DailySummary emptySummary = summary(null, List.of(), List.of());

    // Mock for SummaryService, injected into the resource under test
    @Mock
    SummaryService summaryService;

    @InjectMocks
    SummaryResource resource;


    // =========================================== GET DAILY SUMMARY ================================================================

    /**
     * Returns a daily summary for the given user and date.
     * Verifies that the resource correctly maps the summary returned by SummaryService to the API DTO.
     */
    @Test
    void testGetDailySummary() {
        // when the summaryService is called with the test user and date, return the empty summary
        when(summaryService.generateSummary(USER, DATE)).thenReturn(emptySummary);

        // call the method under test
        si.skupina7.api.model.DailySummary result = resource.getDailySummary(USER, DATE);

        // verify that the returned DTO contains the expected summary data
        assertEquals(USER, result.getUserId());
        assertEquals(DATE, result.getDate());
        assertTrue(result.getSchedule().isEmpty());
        assertTrue(result.getTopReminders().isEmpty());
        assertNull(result.getWeather());

        verify(summaryService).generateSummary(USER, DATE); // verify that the summaryService was called with the correct parameters
    }

    /**
     * Uses the current date in the Europe/Ljubljana time zone when no date is provided.
     */
    @Test
    void testGetDailySummaryNullDateDefault() {
        LocalDate today = LocalDate.now(LJUBLJANA);

        when(summaryService.generateSummary(USER, today)).thenReturn(emptySummary);

        // call the method under test without providing a date
        resource.getDailySummary(USER, null);

        verify(summaryService).generateSummary(USER, today);
    }

    /**
     * Returns null when the summaryService returns null.
     */
    @Test
    void testGetDailySummaryNullResult() {
        when(summaryService.generateSummary(USER, DATE)).thenReturn(null);

        assertNull(resource.getDailySummary(USER, DATE));
    }

    /**
     * Handles null schedule and reminder lists by returning empty lists in the API DTO.
     */
    @Test
    void testGetDailySummaryNullLists() {
        when(summaryService.generateSummary(USER, DATE)).thenReturn(summary(null, null, null));

        si.skupina7.api.model.DailySummary result = resource.getDailySummary(USER, DATE);

        assertTrue(result.getSchedule().isEmpty());
        assertTrue(result.getTopReminders().isEmpty());
    }

    /**
     * Propagates UserNotFoundException when the requested user does not exist.
     */
    @Test
    void testGetDailySummaryUserNotFound() {
        when(summaryService.generateSummary(USER, DATE))
                .thenThrow(new UserNotFoundException("not found"));

        assertThrows(UserNotFoundException.class, () -> resource.getDailySummary(USER, DATE));
    }

    // ===========================================================================================================================================


    // =========================================== MAPPING TO DTO ================================================================================

    /**
     * Verifies that a ScheduleEvent is correctly mapped to the API DTO.
     */
    @Test
    void testMapsScheduleEvent() {
        OffsetDateTime start = OffsetDateTime.parse("2026-05-18T09:00:00+02:00");
        OffsetDateTime end = start.plusHours(1);

        ScheduleEvent event = new ScheduleEvent(
                "event-1",
                "Lecture",
                "Room P1",
                start,
                end,
                null
        );

        when(summaryService.generateSummary(USER, DATE))
                .thenReturn(summary(null, List.of(event), List.of()));

        // get the mapped schedule events from the returned DTO
        var result = resource.getDailySummary(USER, DATE).getSchedule();

        assertEquals(1, result.size());
        assertEquals("event-1", result.get(0).getId());
        assertEquals("Lecture", result.get(0).getTitle());
        assertEquals("Room P1", result.get(0).getDescription());
        assertEquals(start, result.get(0).getStartTime());
        assertEquals(end, result.get(0).getEndTime());
        assertNull(result.get(0).getSource());
    }

    /**
     * Verifies that a Reminder is correctly mapped to the API DTO.
     */
    @Test
    void testMapsReminder() {
        OffsetDateTime dueAt = OffsetDateTime.parse("2026-05-18T12:15:00+02:00");

        Reminder reminder = new Reminder(
                "reminder-1",
                "Submit homework",
                dueAt
        );

        when(summaryService.generateSummary(USER, DATE))
                .thenReturn(summary(null, List.of(), List.of(reminder)));

        // get the mapped reminders from the returned DTO
        var result = resource.getDailySummary(USER, DATE).getTopReminders();

        assertEquals(1, result.size());
        assertEquals("reminder-1", result.get(0).getId());
        assertEquals("Submit homework", result.get(0).getContent());
        assertEquals(dueAt, result.get(0).getDueAt());
    }

    /**
     * Verifies that Weather data is correctly mapped to the API DTO.
     */
    @Test
    void testMapsWeather() {
        Weather weather = new Weather(
                "Ljubljana",
                20.4,
                24.6,
                17.9,
                "Test rain",
                "Test skies",
                "Test description"
        );

        when(summaryService.generateSummary(USER, DATE))
                .thenReturn(summary(weather, List.of(), List.of()));

        // get the mapped weather from the returned DTO
        var result = resource.getDailySummary(USER, DATE).getWeather();

        assertEquals("Ljubljana", result.getCity());
        assertEquals(weather.currentTemperature(), result.getCurrentTemperature());
        assertEquals(weather.maximumTemperature(), result.getMaximumTemperature());
        assertEquals(weather.minimumTemperature(), result.getMinimumTemperature());
        assertEquals("Test rain", result.getPrecipitation());
        assertEquals("Test skies", result.getCloudCover());
        assertEquals("Test description", result.getDescription());
    }

    // ===========================================================================================================================================


    // =========================================== SEND DAILY SUMMARY ============================================================================

    /**
     * Generates and sends a daily summary for the given user and date.
     * Verifies that the resource returns the generated summary.
     */
    @Test
    void testSendDailySummary() {
        when(summaryService.generateAndSendSummary(USER, DATE)).thenReturn(emptySummary);

        // call the method under test
        si.skupina7.api.model.DailySummary result = resource.sendDailySummary(USER, DATE);

        assertEquals(USER, result.getUserId());
        assertEquals(DATE, result.getDate());

        verify(summaryService).generateAndSendSummary(USER, DATE);
    }

    /**
     * Uses the current date in the Europe/Ljubljana time zone when no date is provided.
     */
    @Test
    void testSendDailySummaryNullDateDefault() {
        LocalDate today = LocalDate.now(LJUBLJANA);

        when(summaryService.generateAndSendSummary(USER, today)).thenReturn(emptySummary);

        // call the method under test without providing a date
        resource.sendDailySummary(USER, null);

        verify(summaryService).generateAndSendSummary(USER, today);
    }

    // ===========================================================================================================================================


    // ========================================== HELPERS ========================================================================================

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
}
