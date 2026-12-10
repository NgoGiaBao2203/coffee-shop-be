package coffee.api.scheduler;

import coffee.api.services.services_interface.forecast.ICreateScheduledForecastRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Time-based entry point, like a controller for HTTP: no logic, only calls the service. Checks
 * every hour from 02:00 to 23:00 (Vietnam time) by default, so the first run of a month starts at
 * 02:00 on the 1st and a run missed while the backend was down is caught up at the next check;
 * {@code app.ai.schedule-cron} = "-" turns it off, e.g. when an infrastructure cron starts the run
 * instead.
 */
@Component
@RequiredArgsConstructor
public class ForecastRunScheduler {

  private final ICreateScheduledForecastRunService createScheduledForecastRunService;

  @Scheduled(cron = "${app.ai.schedule-cron:0 0 2-23 * * *}", zone = "Asia/Ho_Chi_Minh")
  public void createMonthlyForecastRun() {
    createScheduledForecastRunService.process();
  }
}
