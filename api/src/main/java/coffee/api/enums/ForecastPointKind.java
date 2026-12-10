package coffee.api.enums;

import lombok.Getter;

/** Kind of a row in {@code monthly_points}: actual revenue or forecast revenue. */
@Getter
public enum ForecastPointKind {
  ACTUAL(0),
  FORECAST(1);

  private final int value;

  ForecastPointKind(int value) {
    this.value = value;
  }

  /** Label of a kind read from the database, or the raw value when it is unknown. */
  public static String labelOf(String value) {
    for (ForecastPointKind kind : values()) {
      if (String.valueOf(kind.value).equals(value)) {
        return kind.name();
      }
    }
    return value;
  }
}
