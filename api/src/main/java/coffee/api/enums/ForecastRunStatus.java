package coffee.api.enums;

import lombok.Getter;

/** Status of a row in {@code forecast_runs}, written by the AI forecasting service. */
@Getter
public enum ForecastRunStatus {
  RUNNING(0),
  SUCCESS(1),
  FAILED(2);

  private final int value;

  ForecastRunStatus(int value) {
    this.value = value;
  }

  /** Label of a status read from the database, or the raw value when it is unknown. */
  public static String labelOf(String value) {
    for (ForecastRunStatus status : values()) {
      if (String.valueOf(status.value).equals(value)) {
        return status.name();
      }
    }
    return value;
  }
}
