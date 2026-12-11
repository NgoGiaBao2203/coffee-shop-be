package coffee.api.dto.result;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.Data;

@Data
public class ForecastTrendResult {
  private UUID shopId;
  private String shopName;
  private UUID drinkId;
  private String drinkKey;
  private String drinkName;
  private String trend;
  private BigDecimal changePct;
  private String model;
  private BigDecimal backtestWape;
}
