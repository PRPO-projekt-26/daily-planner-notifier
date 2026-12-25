package si.skupina7.cdi.client;

import java.time.LocalDate;
import java.util.List;

import org.eclipse.microprofile.rest.client.annotation.ClientHeaderParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import si.skupina7.cdi.model.DailySummary;
import si.skupina7.cdi.model.UserInfo;

/**
 * REST client for communicating with the daily-planner microservice.
 *
 * Base URL is configured in application.properties under:
 *   quarkus.rest-client.planner-api.url
 */
@RegisterRestClient(configKey = "planner-api")
// Automatically attaches the shared secret header to every outgoing request
// so daily-planner knows the call is coming from this trusted microservice.
@ClientHeaderParam(name = "X-Service-Key", value = "${notifier.service-key}")
public interface PlannerClient {

    /**
     * Fetches a single user's daily overview (tasks, events, etc.) for a given date.
     * Example request: GET /api/v1/internal/users/123/daily?date=2026-12-25
     */
    @GET
    @Path("/internal/users/{userId}/daily")
    DailySummary getDailyOverview(
            @PathParam("userId") String userId,
            @QueryParam("date") LocalDate date
    );

    /**
     * Fetches all users from daily-planner (used both by the scheduler to loop
     * through users and by SummaryServiceImpl to look up a user's email).
     * Example request: GET /api/v1/internal/users
     */
    @GET
    @Path("/internal/users")
    List<UserInfo> getAllUsers();
}
