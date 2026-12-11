package coffee.api.enums;

import lombok.Getter;

/** Value of {@code monthly_revenues.value_type}: actual revenue or forecast revenue. */
@Getter
public enum ForecastValueType {
  ACTUAL(0),
  FORECAST(1);

  private final int value;

  ForecastValueType(int value) {
    this.value = value;
  }

  /** Label of a value type read from the database, or the raw value when it is unknown. */
  public static String labelOf(String value) {
    for (ForecastValueType valueType : values()) {
      if (String.valueOf(valueType.value).equals(value)) {
        return valueType.name();
      }
    }
    return value;
  }
}
