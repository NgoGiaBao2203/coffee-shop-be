package coffee.api.dto.request.forecast;

import coffee.api.constants.ValidationMessage;
import coffee.api.constants.ValidationPattern;
import coffee.api.enums.SortDirection;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.Data;

@Data
public class SearchForecastTrendsRequest {

  @Min(value = 1, message = ValidationMessage.PAGE_MIN)
  private int page = 1;

  @Min(value = 1, message = ValidationMessage.SIZE_MIN)
  @Max(value = 100, message = ValidationMessage.SIZE_MAX)
  private int size = 10;

  @Size(max = 100, message = ValidationMessage.SIZE_MAX)
  @Pattern(regexp = ValidationPattern.OPTIONAL_TEXT, message = ValidationMessage.SPECIAL_CHARACTERS)
  private String search;

  private UUID shopId;

  @Pattern(regexp = ValidationPattern.FORECAST_TREND, message = ValidationMessage.STATUS_INVALID)
  private String trend;

  @NotNull(message = ValidationMessage.FIELD_REQUIRED)
  @Pattern(
      regexp = "^(drinkName|trend|changePct|backtestWape)$",
      message = ValidationMessage.SORT_BY_INVALID)
  private String sortBy = "changePct";

  @NotNull(message = ValidationMessage.FIELD_REQUIRED)
  private SortDirection sortDirection = SortDirection.ASC;

  public int calcOffset() {
    return (page - 1) * size;
  }

  public int totalPages(long totalElements) {
    return (int) Math.ceil((double) totalElements / size);
  }

  public String trimmedSearch() {
    if (search == null || search.isBlank()) return null;
    return search.trim();
  }

  public String trimmedTrend() {
    if (trend == null || trend.isBlank()) return null;
    return trend.trim();
  }

  public String directionValue() {
    return sortDirection.name();
  }
}
