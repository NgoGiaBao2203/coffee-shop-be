package coffee.api.exceptions;

/** The AI forecast service is not configured, can not be reached or refused the request. */
public class AiServiceUnavailableException extends RuntimeException {
  public AiServiceUnavailableException(String message) {
    super(message);
  }

  public AiServiceUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
