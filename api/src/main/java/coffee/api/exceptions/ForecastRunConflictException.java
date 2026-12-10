package coffee.api.exceptions;

/** A forecast run is in progress or was started too recently to start another one. */
public class ForecastRunConflictException extends RuntimeException {
  public ForecastRunConflictException(String message) {
    super(message);
  }
}
