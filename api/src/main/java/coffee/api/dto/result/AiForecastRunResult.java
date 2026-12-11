package coffee.api.dto.result;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Data;

/** Run the AI service started, as returned by its {@code POST /api/forecasts/runs}. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiForecastRunResult {
  private UUID forecastRunId;
  private String status;
  private LocalDate asOf;
  private Integer horizonMonths;
}
