package coffee.api.services.services_implement.forecast.common;

import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.ForecastRunStatus;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * 30-minute gap between two forecast runs; shared by the manual and the scheduled forecast run
 * services so both count from the start of the latest run, whoever started it.
 */
@Component
public class ForecastRunGapChecker {

  public static final long MIN_MINUTES_BETWEEN_RUNS = 30;

  /** True when the run started less than 30 minutes ago; false for no run or no start time. */
  public boolean isRecent(ForecastRunResult run) {
    // started_at is written in Vietnam time, the JVM default time zone (see ApiApplication)
    return run != null
        && run.getStartedAt() != null
        && run.getStartedAt().plusMinutes(MIN_MINUTES_BETWEEN_RUNS).isAfter(LocalDateTime.now());
  }

  /** True when the AI service has not finished the run yet. */
  public boolean isRunning(ForecastRunResult run) {
    return String.valueOf(ForecastRunStatus.RUNNING.getValue()).equals(run.getStatus());
  }
}
