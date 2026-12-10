package coffee.api.dto.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class ForecastPointResult {
  private LocalDate month;
  private String kind;
  private BigDecimal revenue;
  private Boolean isPartial;
}
