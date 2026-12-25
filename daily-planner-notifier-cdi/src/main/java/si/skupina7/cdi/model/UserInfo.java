package si.skupina7.cdi.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Tells Jackson to safely ignore any extra JSON fields from daily-planner (like name, password, etc.)
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserInfo {

    public String id;
    public String email;
}
