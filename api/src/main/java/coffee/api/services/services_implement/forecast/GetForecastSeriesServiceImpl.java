package coffee.api.services.services_implement.forecast;

import coffee.api.constants.ErrorMessage;
import coffee.api.dto.request.forecast.SearchForecastSeriesRequest;
import coffee.api.dto.response.forecast.GetForecastSeriesResponse;
import coffee.api.dto.result.ForecastPointResult;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.ForecastPointKind;
import coffee.api.enums.ForecastRunStatus;
import coffee.api.enums.ResponseCode;
import coffee.api.mapper.CommonMapper;
import coffee.api.mapper.GetForecastSeriesMapper;
import coffee.api.services.services_implement.revenue.common.RevenueFilterResolver;
import coffee.api.services.services_interface.forecast.IGetForecastSeriesService;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetForecastSeriesServiceImpl implements IGetForecastSeriesService {

  private final GetForecastSeriesMapper getForecastSeriesMapper;
  private final CommonMapper commonMapper;
  private final RevenueFilterResolver revenueFilterResolver;

  @Override
  public GetForecastSeriesResponse process(
      SearchForecastSeriesRequest request,
      String currentUserRoleName,
      UUID currentUserShopId,
      UUID currentUserId) {

    // 1. Verify role and shop permission (null shop = whole chain, OWNER only)
    UUID targetShopId =
        revenueFilterResolver.resolveTargetShopId(
            request.getShopId(),
            currentUserRoleName,
            currentUserShopId,
            currentUserId,
            ErrorMessage.FORECAST_ACCESS_DENIED);
    String itemKey = request.normalizedItemKey();

    // 2. Read the latest successful forecast run
    ForecastRunResult run =
        commonMapper.findLatestForecastRun(ForecastRunStatus.SUCCESS.getValue());
    if (run == null) {
      return GetForecastSeriesResponse.of(
          ResponseCode.SUCCESS,
          "No forecast is available yet",
          null,
          targetShopId,
          itemKey,
          Collections.emptyList());
    }

    // 3. Get monthly actual and forecast revenue of the item (or of every item summed)
    List<ForecastPointResult> points =
        getForecastSeriesMapper.getForecastSeries(
            run.getForecastRunId(),
            run.getAsOf(),
            targetShopId,
            itemKey,
            currentUserRoleName,
            currentUserShopId);
    if (points == null) {
      points = Collections.emptyList();
    }
    points.forEach(point -> point.setKind(ForecastPointKind.labelOf(point.getKind())));

    // 4. Return the chart points and the run they come from
    String message =
        points.isEmpty() ? "No forecast series found" : "Get forecast series successfully";
    return GetForecastSeriesResponse.of(
        ResponseCode.SUCCESS, message, run, targetShopId, itemKey, points);
  }
}
