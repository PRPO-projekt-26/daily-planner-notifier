package si.skupina7.cdi.exceptions;

public class UpstreamServiceException extends RuntimeException {

    public UpstreamServiceException(String message) {
        super(message);
    }


    // cause allows to chain exceptions, preserving the original exception that caused this one
    // we use it when calling daily-planner service via PlannerClient, so we can see the original exception 
    // that caused the failure (e.g. HTTP 500, timeout, etc.)
    public UpstreamServiceException(String message, Throwable cause) {  
    super(message, cause);
}
}
