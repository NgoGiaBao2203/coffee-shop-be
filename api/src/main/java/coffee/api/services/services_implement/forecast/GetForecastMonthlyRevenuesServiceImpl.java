package coffee.api.services.services_implement.forecast;

import coffee.api.constants.ErrorMessage;
import coffee.api.dto.request.forecast.SearchForecastMonthlyRevenuesRequest;
import coffee.api.dto.response.forecast.GetForecastMonthlyRevenuesResponse;
import coffee.api.dto.result.ForecastMonthlyRevenueResult;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.ForecastRunStatus;
import coffee.api.enums.ForecastValueType;
import coffee.api.enums.ResponseCode;
import coffee.api.mapper.CommonMapper;
import coffee.api.mapper.GetForecastMonthlyRevenuesMapper;
import coffee.api.services.services_implement.revenue.common.RevenueFilterResolver;
import coffee.api.services.services_interface.forecast.IGetForecastMonthlyRevenuesService;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetForecastMonthlyRevenuesServiceImpl implements IGetForecastMonthlyRevenuesService {

  private final GetForecastMonthlyRevenuesMapper getForecastMonthlyRevenuesMapper;
  private final CommonMapper commonMapper;
  private final RevenueFilterResolver revenueFilterResolver;

  @Override
  public GetForecastMonthlyRevenuesResponse process(
      SearchForecastMonthlyRevenuesRequest request,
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
    String drinkKey = request.normalizedDrinkKey();

    // 2. Read the latest successful forecast run
    ForecastRunResult run =
        commonMapper.findLatestForecastRun(ForecastRunStatus.SUCCESS.getValue());
    if (run == null) {
      return GetForecastMonthlyRevenuesResponse.of(
          ResponseCode.SUCCESS,
          "No forecast is available yet",
          null,
          targetShopId,
          drinkKey,
          Collections.emptyList());
    }

    // 3. Get monthly actual and forecast revenue of the drink (or of every drink summed)
    List<ForecastMonthlyRevenueResult> monthlyRevenues =
        getForecastMonthlyRevenuesMapper.getForecastMonthlyRevenues(
            run.getForecastRunId(),
            run.getAsOf(),
            targetShopId,
            drinkKey,
            currentUserRoleName,
            currentUserShopId);
    if (monthlyRevenues == null) {
      monthlyRevenues = Collections.emptyList();
    }
    monthlyRevenues.forEach(
        monthlyRevenue ->
            monthlyRevenue.setValueType(ForecastValueType.labelOf(monthlyRevenue.getValueType())));

    // 4. Return the monthly revenues and the run they come from
    String message =
        monthlyRevenues.isEmpty()
            ? "No forecast monthly revenues found"
            : "Get forecast monthly revenues successfully";
    return GetForecastMonthlyRevenuesResponse.of(
        ResponseCode.SUCCESS, message, run, targetShopId, drinkKey, monthlyRevenues);
  }
}
