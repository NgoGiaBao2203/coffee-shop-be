package coffee.api.services.services_implement.forecast;

import coffee.api.dto.response.forecast.GetForecastStatusResponse;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.ForecastRunStatus;
import coffee.api.enums.ResponseCode;
import coffee.api.enums.Roles;
import coffee.api.mapper.CommonMapper;
import coffee.api.services.services_interface.forecast.IGetForecastStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetForecastStatusServiceImpl implements IGetForecastStatusService {

  private final CommonMapper commonMapper;

  /**
   * Latest forecast run of the whole chain and the time of the last successful one. Runs are not
   * per shop, so OWNER and MANAGER see the same status; only OWNER sees why a run failed.
   */
  @Override
  public GetForecastStatusResponse process(String currentUserRoleName) {

    // 1. Get the latest run, whatever its status
    ForecastRunResult latestRun = commonMapper.findLatestForecastRun(null);
    if (latestRun == null) {
      return GetForecastStatusResponse.of(
          ResponseCode.SUCCESS, "No forecast has been run yet", null, null);
    }
    latestRun.setStatus(ForecastRunStatus.labelOf(latestRun.getStatus()));
    // The AI error text is technical (stack or database details), meant for the OWNER only
    if (!Roles.OWNER.getValue().equals(currentUserRoleName)) {
      latestRun.setErrorMessage(null);
    }

    // 2. Get the last successful run, the one the dashboard shows
    ForecastRunResult lastSuccess =
        commonMapper.findLatestForecastRun(ForecastRunStatus.SUCCESS.getValue());

    // 3. Return the latest run and when the forecast was last updated
    return GetForecastStatusResponse.of(
        ResponseCode.SUCCESS,
        "Get forecast status successfully",
        lastSuccess != null ? lastSuccess.getFinishedAt() : null,
        latestRun);
  }
}
