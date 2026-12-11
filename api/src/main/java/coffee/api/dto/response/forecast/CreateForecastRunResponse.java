package coffee.api.dto.response.forecast;

import coffee.api.dto.response.base_response.BaseApiResponse;
import coffee.api.dto.result.AiForecastRunResult;
import coffee.api.enums.ResponseCode;
import coffee.api.utils.MdcUtil;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDate;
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
  "status",
  "asOf",
  "horizonMonths"
})
public class CreateForecastRunResponse extends BaseApiResponse {
  private UUID forecastRunId;
  private String status;
  private LocalDate asOf;
  private Integer horizonMonths;

  public static CreateForecastRunResponse of(
      ResponseCode responseCode, String message, AiForecastRunResult run) {
    return CreateForecastRunResponse.builder()
        .code(responseCode.getCode())
        .message(message)
        .traceId(MdcUtil.getTraceId())
        .forecastRunId(run.getForecastRunId())
        .status(run.getStatus())
        .asOf(run.getAsOf())
        .horizonMonths(run.getHorizonMonths())
        .build();
  }
}
