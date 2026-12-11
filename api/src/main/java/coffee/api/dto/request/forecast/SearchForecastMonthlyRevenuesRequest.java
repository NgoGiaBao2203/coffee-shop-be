package coffee.api.dto.request.forecast;

import coffee.api.constants.ValidationMessage;
import coffee.api.constants.ValidationPattern;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;
import lombok.Data;

@Data
public class SearchForecastMonthlyRevenuesRequest {

  private UUID shopId;

  @Size(max = 100, message = ValidationMessage.SIZE_MAX)
  @Pattern(regexp = ValidationPattern.OPTIONAL_TEXT, message = ValidationMessage.SPECIAL_CHARACTERS)
  private String drinkKey;

  /**
   * Drink key as the AI service stores it (NFC, lowercase, single spaces), or null for every drink.
   */
  public String normalizedDrinkKey() {
    if (drinkKey == null || drinkKey.isBlank()) return null;
    String nfc = Normalizer.normalize(drinkKey, Normalizer.Form.NFC);
    return String.join(" ", nfc.toLowerCase(Locale.ROOT).trim().split("\\s+"));
  }
}
