package coffee.api.dto.response.forecast;

import coffee.api.dto.response.base_response.BaseApiResponse;
import coffee.api.dto.response.base_response.PaginationMeta;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.dto.result.ForecastTrendResult;
import coffee.api.enums.ResponseCode;
import coffee.api.utils.MdcUtil;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonPropertyOrder({
  "code",
  "message",
  "traceId",
  "forecastRunId",
  "asOf",
  "lastUpdatedAt",
  "items",
  "pagination"
})
public class GetForecastTrendsResponse extends BaseApiResponse {
  private UUID forecastRunId;
  private LocalDate asOf;
  private LocalDateTime lastUpdatedAt;
  private List<ForecastTrendResult> items;
  private PaginationMeta pagination;

  /** {@code run} is the latest successful forecast run, or null when none exists yet. */
  public static GetForecastTrendsResponse of(
      ResponseCode responseCode,
      String message,
      ForecastRunResult run,
      List<ForecastTrendResult> items,
      PaginationMeta pagination) {
    return GetForecastTrendsResponse.builder()
        .code(responseCode.getCode())
        .message(message)
        .traceId(MdcUtil.getTraceId())
        .forecastRunId(run != null ? run.getForecastRunId() : null)
        .asOf(run != null ? run.getAsOf() : null)
        .lastUpdatedAt(run != null ? run.getFinishedAt() : null)
        .items(items)
        .pagination(pagination)
        .build();
  }
}
