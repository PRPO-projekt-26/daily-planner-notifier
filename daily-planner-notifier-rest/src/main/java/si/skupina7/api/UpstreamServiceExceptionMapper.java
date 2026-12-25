package si.skupina7.api;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import si.skupina7.cdi.exceptions.UpstreamServiceException;

@Provider
public class UpstreamServiceExceptionMapper implements ExceptionMapper<UpstreamServiceException> {

    @Override
    public Response toResponse(UpstreamServiceException exception) {
        return Response.status(Response.Status.BAD_GATEWAY)
                .entity(exception.getMessage())
                .build();
    }
}
