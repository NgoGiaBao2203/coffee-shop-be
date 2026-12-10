package coffee.api.services.services_implement.forecast;

import coffee.api.constants.ErrorMessage;
import coffee.api.dto.request.forecast.SearchForecastTrendsRequest;
import coffee.api.dto.response.base_response.PaginationMeta;
import coffee.api.dto.response.forecast.GetForecastTrendsResponse;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.dto.result.ForecastTrendResult;
import coffee.api.enums.ForecastRunStatus;
import coffee.api.enums.ResponseCode;
import coffee.api.mapper.CommonMapper;
import coffee.api.mapper.GetForecastTrendsMapper;
import coffee.api.services.services_implement.revenue.common.RevenueFilterResolver;
import coffee.api.services.services_interface.forecast.IGetForecastTrendsService;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetForecastTrendsServiceImpl implements IGetForecastTrendsService {

  private final GetForecastTrendsMapper getForecastTrendsMapper;
  private final CommonMapper commonMapper;
  private final RevenueFilterResolver revenueFilterResolver;

  @Override
  public GetForecastTrendsResponse process(
      SearchForecastTrendsRequest request,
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

    // 2. Read the latest successful forecast run
    ForecastRunResult run =
        commonMapper.findLatestForecastRun(ForecastRunStatus.SUCCESS.getValue());
    if (run == null) {
      return GetForecastTrendsResponse.of(
          ResponseCode.SUCCESS,
          "No forecast is available yet",
          null,
          Collections.emptyList(),
          buildPagination(request, 0));
    }

    // 3. Count items matching shop, trend and search filters
    long totalElements =
        getForecastTrendsMapper.countForecastTrendsFiltered(
            run.getForecastRunId(),
            targetShopId,
            request.trimmedTrend(),
            request.trimmedSearch(),
            currentUserRoleName,
            currentUserShopId);

    // 4. Get the trends of the requested page
    List<ForecastTrendResult> trends =
        fetchTrends(
            request, run, targetShopId, currentUserRoleName, currentUserShopId, totalElements);

    // 5. Return trends, the run they come from and pagination
    String message =
        trends.isEmpty() ? "No forecast trends found" : "Get forecast trends successfully";
    return GetForecastTrendsResponse.of(
        ResponseCode.SUCCESS, message, run, trends, buildPagination(request, totalElements));
  }

  /** Get trends only when matching items exist. */
  private List<ForecastTrendResult> fetchTrends(
      SearchForecastTrendsRequest request,
      ForecastRunResult run,
      UUID targetShopId,
      String currentUserRoleName,
      UUID currentUserShopId,
      long totalElements) {
    if (totalElements == 0) {
      return Collections.emptyList();
    }
    List<ForecastTrendResult> trends =
        getForecastTrendsMapper.getForecastTrendsFiltered(
            run.getForecastRunId(),
            targetShopId,
            request.trimmedTrend(),
            request.trimmedSearch(),
            request.getSortBy(),
            request.directionValue(),
            request.getSize(),
            request.calcOffset(),
            currentUserRoleName,
            currentUserShopId);
    return trends != null ? trends : Collections.emptyList();
  }

  /** Build pagination from request and total matching items. */
  private PaginationMeta buildPagination(SearchForecastTrendsRequest request, long totalElements) {
    return PaginationMeta.builder()
        .page(request.getPage())
        .size(request.getSize())
        .totalElements(totalElements)
        .totalPages(request.totalPages(totalElements))
        .build();
  }
}
