package coffee.api.services.services_implement.forecast;

import coffee.api.constants.ErrorMessage;
import coffee.api.dto.result.AiForecastRunResult;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.Roles;
import coffee.api.exceptions.ForecastRunConflictException;
import coffee.api.exceptions.InvalidRequestException;
import coffee.api.mapper.CommonMapper;
import coffee.api.services.services_implement.forecast.common.ForecastAiClient;
import coffee.api.services.services_implement.forecast.common.ForecastRunGapChecker;
import coffee.api.services.services_interface.forecast.ICreateForecastRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreateForecastRunServiceImpl implements ICreateForecastRunService {

  private final CommonMapper commonMapper;
  private final ForecastRunGapChecker forecastRunGapChecker;
  private final ForecastAiClient forecastAiClient;

  /** OWNER asks the AI service to recompute the forecast now, at most once every 30 minutes. */
  @Override
  public AiForecastRunResult process(String currentUserRoleName) {

    // 1. Only OWNER refreshes the forecast (it covers every shop of the chain)
    if (!Roles.OWNER.getValue().equals(currentUserRoleName)) {
      throw new InvalidRequestException(ErrorMessage.FORECAST_RUN_OWNER_ONLY);
    }

    // 2. Refuse while the latest run is recent; an older RUNNING row is left to the AI service,
    // which answers 409 if that run is still alive and marks it failed otherwise
    ForecastRunResult latestRun = commonMapper.findLatestForecastRun(null);
    if (forecastRunGapChecker.isRecent(latestRun)) {
      throw new ForecastRunConflictException(
          forecastRunGapChecker.isRunning(latestRun)
              ? ErrorMessage.FORECAST_RUN_IN_PROGRESS
              : ErrorMessage.FORECAST_RUN_TOO_SOON);
    }

    // 3. Start the run on the AI service; it trains in the background
    return forecastAiClient.startRun();
  }
}
