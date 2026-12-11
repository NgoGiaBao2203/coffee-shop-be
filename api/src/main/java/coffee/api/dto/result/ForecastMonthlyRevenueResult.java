package coffee.api.dto.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class ForecastMonthlyRevenueResult {
  private LocalDate monthStart;
  private String valueType;
  private BigDecimal revenue;
  private Boolean isPartial;
}
