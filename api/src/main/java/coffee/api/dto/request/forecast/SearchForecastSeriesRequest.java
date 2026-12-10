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
public class SearchForecastSeriesRequest {

  private UUID shopId;

  @Size(max = 100, message = ValidationMessage.SIZE_MAX)
  @Pattern(regexp = ValidationPattern.OPTIONAL_TEXT, message = ValidationMessage.SPECIAL_CHARACTERS)
  private String itemKey;

  /**
   * Item key as the AI service stores it (NFC, lowercase, single spaces), or null for every item.
   */
  public String normalizedItemKey() {
    if (itemKey == null || itemKey.isBlank()) return null;
    String nfc = Normalizer.normalize(itemKey, Normalizer.Form.NFC);
    return String.join(" ", nfc.toLowerCase(Locale.ROOT).trim().split("\\s+"));
  }
}
