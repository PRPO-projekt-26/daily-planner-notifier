
package si.skupina7.cdi;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import si.skupina7.cdi.client.PlannerClient;
import si.skupina7.cdi.model.UserInfo;

@ExtendWith(MockitoExtension.class)
public class DailySummarySchedulerTest {

    // Current date in the Europe/Ljubljana time zone
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Ljubljana"));

    // Example users, reused across tests
    private final UserInfo firstUser = user("user-1", "first@example.com");
    private final UserInfo secondUser = user("user-2", "second@example.com");

    // Mocks for SummaryService and PlannerClient, injected into the scheduler under test
    @Mock
    SummaryService summaryService;

    @Mock
    PlannerClient plannerClient;

    @InjectMocks
    DailySummaryScheduler scheduler;


    // =========================================== SEND DAILY SUMMARIES ===========================================================================

    /**
     * Sends a daily summary to every user returned by the PlannerClient.
     * Verifies that generateAndSendSummary is called once for each user.
     */
    @Test
    void testSendsSummaryToEveryUser() {
        // when the plannerClient is called, return the two example users
        when(plannerClient.getAllUsers()).thenReturn(List.of(firstUser, secondUser));

        // call the method under test
        scheduler.sendDailySummaries();

        verify(summaryService).generateAndSendSummary("user-1", TODAY);
        verify(summaryService).generateAndSendSummary("user-2", TODAY);
        verifyNoMoreInteractions(summaryService);
    }

    /**
     * Does not generate any summaries when no users are returned by the PlannerClient.
     */
    @Test
    void testNoUsers() {
        when(plannerClient.getAllUsers()).thenReturn(List.of());

        // call the method under test
        scheduler.sendDailySummaries();

        verifyNoInteractions(summaryService);
    }

    /**
     * Handles an error when fetching users without throwing an exception.
     * Verifies that no summaries are generated when fetching users fails.
     */
    @Test
    void testFetchingUsersFails() {
        // simulate the plannerClient failing to fetch users
        when(plannerClient.getAllUsers())
                .thenThrow(new RuntimeException("Connection refused"));

        assertDoesNotThrow(() -> scheduler.sendDailySummaries());

        verifyNoInteractions(summaryService);
    }

    /**
     * Continues sending summaries to other users when generating or sending a summary fails for one user.
     */
    @Test
    void testOneFailingUserDoesNotStopOthers() {
        when(plannerClient.getAllUsers()).thenReturn(List.of(firstUser, secondUser));

        // simulate sending a summary failing for the first user
        doThrow(new RuntimeException("Mail failed"))
                .when(summaryService).generateAndSendSummary("user-1", TODAY);

        // simulate successful processing of the second user
        doReturn(null)
                .when(summaryService).generateAndSendSummary("user-2", TODAY);

        assertDoesNotThrow(() -> scheduler.sendDailySummaries());

        verify(summaryService).generateAndSendSummary("user-2", TODAY);
    }

    // ===========================================================================================================================================


    // ========================================== HELPERS ========================================================================================

    /**
     * Creates a new UserInfo instance.
     * @param id the user's ID
     * @param email the user's email
     * @return a new UserInfo instance
     */
    private static UserInfo user(String id, String email) {
        UserInfo user = new UserInfo();
        user.id = id;
        user.email = email;
        return user;
    }
}
