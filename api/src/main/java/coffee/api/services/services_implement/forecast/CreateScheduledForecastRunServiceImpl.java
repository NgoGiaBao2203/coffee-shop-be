package coffee.api.services.services_implement.forecast;

import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.ForecastRunStatus;
import coffee.api.exceptions.AiServiceUnavailableException;
import coffee.api.exceptions.ForecastRunConflictException;
import coffee.api.mapper.CommonMapper;
import coffee.api.services.services_implement.forecast.common.ForecastAiClient;
import coffee.api.services.services_implement.forecast.common.ForecastRunGapChecker;
import coffee.api.services.services_interface.forecast.ICreateScheduledForecastRunService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreateScheduledForecastRunServiceImpl implements ICreateScheduledForecastRunService {

  private final CommonMapper commonMapper;
  private final ForecastRunGapChecker forecastRunGapChecker;
  private final ForecastAiClient forecastAiClient;

  /**
   * Hourly check that makes sure each month gets one successful forecast run. A missed hour
   * (backend down, AI service down, failed run) is caught up at the next check, so no month is
   * skipped. No role check (nobody clicked); failures are logged since there is no caller.
   */
  @Override
  public void process() {

    // 1. This month already has a successful run: nothing to do until next month
    ForecastRunResult latestSuccess =
        commonMapper.findLatestForecastRun(ForecastRunStatus.SUCCESS.getValue());
    if (startedThisMonth(latestSuccess)) {
      return;
    }

    // 2. A run started less than 30 minutes ago (still running or just failed): next check
    ForecastRunResult latestRun = commonMapper.findLatestForecastRun(null);
    if (forecastRunGapChecker.isRecent(latestRun)) {
      log.info("Scheduled forecast run waits: a run started less than 30 minutes ago");
      return;
    }

    try {
      // 3. Start the run on the AI service
      forecastAiClient.startRun();
      log.info("Scheduled forecast run started");
    } catch (ForecastRunConflictException ex) {
      // 4. Another backend instance or a manual refresh already started a run
      log.info("Scheduled forecast run skipped: {}", ex.getMessage());
    } catch (AiServiceUnavailableException ex) {
      // 5. The next hourly check tries again
      log.error("Scheduled forecast run not started: {}", ex.getMessage(), ex.getCause());
    }
  }

  private boolean startedThisMonth(ForecastRunResult run) {
    // started_at is written in Vietnam time, the JVM default time zone (see ApiApplication)
    LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
    return run != null && run.getStartedAt() != null && !run.getStartedAt().isBefore(monthStart);
  }
}
