package coffee.api.dto.response.forecast;

import coffee.api.dto.response.base_response.BaseApiResponse;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.ResponseCode;
import coffee.api.utils.MdcUtil;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonPropertyOrder({"code", "message", "traceId", "lastUpdatedAt", "latestRun"})
public class GetForecastStatusResponse extends BaseApiResponse {
  private LocalDateTime lastUpdatedAt;
  private ForecastRunResult latestRun;

  public static GetForecastStatusResponse of(
      ResponseCode responseCode,
      String message,
      LocalDateTime lastUpdatedAt,
      ForecastRunResult latestRun) {
    return GetForecastStatusResponse.builder()
        .code(responseCode.getCode())
        .message(message)
        .traceId(MdcUtil.getTraceId())
        .lastUpdatedAt(lastUpdatedAt)
        .latestRun(latestRun)
        .build();
  }
}
