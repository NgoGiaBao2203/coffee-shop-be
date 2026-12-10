package coffee.api.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

/** HTTP client of the AI forecast service, and scheduling for the monthly forecast run. */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class AiServiceConfig {

  public static final String SERVICE_KEY_HEADER = "X-Service-Key";

  private final AiServiceProperties aiServiceProperties;

  @Bean
  public RestClient forecastAiRestClient(RestClient.Builder builder) {
    // Short timeouts: the AI service answers 202 at once and trains in the background
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(aiServiceProperties.getConnectTimeout());
    requestFactory.setReadTimeout(aiServiceProperties.getReadTimeout());
    String baseUrl = aiServiceProperties.getBaseUrl();
    String apiKey = aiServiceProperties.getApiKey();
    return builder
        .baseUrl(baseUrl != null ? baseUrl : "")
        .defaultHeader(SERVICE_KEY_HEADER, apiKey != null ? apiKey : "")
        .requestFactory(requestFactory)
        .build();
  }
}
