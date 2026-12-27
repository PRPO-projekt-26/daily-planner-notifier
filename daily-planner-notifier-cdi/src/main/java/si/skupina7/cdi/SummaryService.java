package si.skupina7.cdi;

import java.time.LocalDate;

import si.skupina7.cdi.model.DailySummary;

public interface SummaryService {
    DailySummary generateSummary(String userId, LocalDate date);
    DailySummary generateAndSendSummary(String userId, LocalDate date);
}
