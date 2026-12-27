package si.skupina7.api;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

/*
 Runs before every endpoint to protect internal API routes.
 Checks that the incoming request includes a valid X-Service-Key header matching
 the configured notifier.service-key property. If the key is missing or wrong,
 the request is stopped immediately with 401 Unauthorized.

 Non-API endpoints (Swagger, /q/health, Dev UI, ...) are skipped
(since browsers and health probes don't send your X-Service-Key header)
*/
@Provider
public class ServiceKeyFilter implements ContainerRequestFilter {

    @ConfigProperty(name = "notifier.service-key")
    String expectedKey;

    @Override
    public void filter(ContainerRequestContext ctx) {
        // Skip non-API paths like /q/health or Swagger UI
        if (!ctx.getUriInfo().getPath().startsWith("/api/v1/")) {
            return;
        }

        // Reject the request if the header is missing or does not match
        String providedKey = ctx.getHeaderString("X-Service-Key");
        if (!expectedKey.equals(providedKey)) {
            ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(new Error("Missing or invalid service key"))
                    .build());
        }
    }
}
