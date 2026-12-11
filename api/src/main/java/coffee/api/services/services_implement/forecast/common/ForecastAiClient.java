package coffee.api.services.services_implement.forecast.common;

import coffee.api.config.AiServiceProperties;
import coffee.api.constants.ErrorMessage;
import coffee.api.dto.result.AiForecastRunResult;
import coffee.api.exceptions.AiServiceUnavailableException;
import coffee.api.exceptions.ForecastRunConflictException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Calls the AI forecast service; shared by the manual and the scheduled forecast run services. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ForecastAiClient {

  static final String START_RUN_PATH = "/api/forecasts/runs";

  private final RestClient forecastAiRestClient;
  private final AiServiceProperties aiServiceProperties;

  /**
   * Ask the AI service to start a forecast run. It answers 202 at once and trains in the
   * background, so the run is still RUNNING when this returns.
   */
  public AiForecastRunResult startRun() {
    if (!aiServiceProperties.isConfigured()) {
      throw new AiServiceUnavailableException("AI service URL or key is not configured");
    }
    AiForecastRunResult run;
    try {
      run =
          forecastAiRestClient
              .post()
              .uri(START_RUN_PATH)
              .retrieve()
              .body(AiForecastRunResult.class);
    } catch (RestClientResponseException ex) {
      // 409: the AI service holds a lock while a run is active
      if (ex.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
        throw new ForecastRunConflictException(ErrorMessage.FORECAST_RUN_IN_PROGRESS);
      }
      // 401 means the key differs from the AI service's API_KEY: a deployment problem
      throw new AiServiceUnavailableException(
          "AI service answered " + ex.getStatusCode().value() + " to " + START_RUN_PATH, ex);
    } catch (ResourceAccessException ex) {
      throw new AiServiceUnavailableException("AI service can not be reached", ex);
    }
    if (run == null || run.getForecastRunId() == null) {
      throw new AiServiceUnavailableException("AI service returned no run id");
    }
    log.info("Forecast run {} started (as of {})", run.getForecastRunId(), run.getAsOf());
    return run;
  }
}
