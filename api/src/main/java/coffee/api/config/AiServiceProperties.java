package coffee.api.config;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Where the AI forecast service runs and the key it expects (set through environment vars). */
@Component
@ConfigurationProperties(prefix = "app.ai")
@Data
public class AiServiceProperties {
  private String baseUrl;
  // Same value as API_KEY of coffee-shop-ai; never sent to the frontend
  private String apiKey;
  private Duration connectTimeout = Duration.ofSeconds(3);
  private Duration readTimeout = Duration.ofSeconds(10);

  /** False when the URL or the key is missing, so no call is made to the AI service. */
  public boolean isConfigured() {
    return baseUrl != null && !baseUrl.isBlank() && apiKey != null && !apiKey.isBlank();
  }
}
