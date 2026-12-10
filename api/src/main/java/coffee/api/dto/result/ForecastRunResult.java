package coffee.api.dto.result;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Data;

@Data
public class ForecastRunResult {
  private UUID forecastRunId;
  private String status;
  private LocalDate asOf;
  private Integer horizonMonths;
  private Integer seriesCount;
  private String errorMessage;
  private LocalDateTime startedAt;
  private LocalDateTime finishedAt;
}
