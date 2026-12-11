package coffee.api.services.services_implement.forecast;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import coffee.api.config.AiServiceConfig;
import coffee.api.config.AiServiceProperties;
import coffee.api.dto.result.AiForecastRunResult;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.Roles;
import coffee.api.exceptions.AiServiceUnavailableException;
import coffee.api.exceptions.ForecastRunConflictException;
import coffee.api.exceptions.InvalidRequestException;
import coffee.api.mapper.CommonMapper;
import coffee.api.services.services_implement.forecast.common.ForecastAiClient;
import coffee.api.services.services_implement.forecast.common.ForecastRunGapChecker;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
public class CreateForecastRunServiceImplTest {

  private static final String AI_BASE_URL = "http://ai.test";
  private static final String AI_KEY = "test-service-key";
  private static final String AI_RUN_URL = AI_BASE_URL + "/api/forecasts/runs";
  private static final UUID RUN_ID = UUID.fromString("00000000-0000-0000-0000-000000000801");
  private static final String STARTED_BODY =
      """
      {"code":"S0001","message":"Forecast run started",
       "forecastRunId":"00000000-0000-0000-0000-000000000801","status":"RUNNING",
       "asOf":"2026-12-10","horizonMonths":3,"trendCount":0}
      """;

  @Mock private CommonMapper commonMapper;

  // Real common helpers (ForecastRunGapChecker, ForecastAiClient); the AI service is faked by
  // MockRestServiceServer
  private MockRestServiceServer aiServer;
  private AiServiceProperties aiProperties;
  private CreateForecastRunServiceImpl service;

  @BeforeEach
  void setUp() {
    aiProperties = new AiServiceProperties();
    aiProperties.setBaseUrl(AI_BASE_URL);
    aiProperties.setApiKey(AI_KEY);
    RestClient.Builder builder =
        RestClient.builder()
            .baseUrl(AI_BASE_URL)
            .defaultHeader(AiServiceConfig.SERVICE_KEY_HEADER, AI_KEY);
    aiServer = MockRestServiceServer.bindTo(builder).build();
    service =
        new CreateForecastRunServiceImpl(
            commonMapper,
            new ForecastRunGapChecker(),
            new ForecastAiClient(builder.build(), aiProperties));
  }

  // =========================================================================
  // HELPER STUB & VERIFY METHODS
  // =========================================================================

  private ForecastRunResult latestRun(String status, long startedMinutesAgo) {
    ForecastRunResult run = new ForecastRunResult();
    run.setForecastRunId(UUID.fromString("00000000-0000-0000-0000-000000000701"));
    run.setStatus(status);
    run.setStartedAt(LocalDateTime.now().minusMinutes(startedMinutesAgo));
    return run;
  }

  private void stubLatestRun(ForecastRunResult run) {
    when(commonMapper.findLatestForecastRun(null)).thenReturn(run);
  }

  private void expectAiAnswer(HttpStatus status, String body) {
    aiServer
        .expect(requestTo(AI_RUN_URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header(AiServiceConfig.SERVICE_KEY_HEADER, AI_KEY))
        .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));
  }

  private void expectNoAiCall() {
    aiServer.expect(never(), requestTo(AI_RUN_URL));
  }

  private AiForecastRunResult processAsOwner() {
    return service.process(Roles.OWNER.getValue());
  }

  // =========================================================================
  // SERVICE PROCESS - NORMAL & BUSINESS CASES
  // =========================================================================

  @Test
  void process_Success_WhenNoRunExistsYet_TC001() {
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    AiForecastRunResult result = processAsOwner();

    assertEquals(RUN_ID, result.getForecastRunId());
    assertEquals("RUNNING", result.getStatus());
    assertEquals(LocalDate.of(2026, 12, 10), result.getAsOf());
    assertEquals(3, result.getHorizonMonths());
    verify(commonMapper).findLatestForecastRun(null);
    aiServer.verify();
  }

  @ParameterizedTest
  @ValueSource(strings = {"1", "2"})
  void process_Success_WhenLatestRunStartedMoreThan30MinutesAgo_TC002(String status) {
    stubLatestRun(latestRun(status, 31));
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertEquals(RUN_ID, processAsOwner().getForecastRunId());
    aiServer.verify();
  }

  @Test
  void process_Success_LetsAiServiceDecide_WhenRunningRowIsOlderThan30Minutes_TC003() {
    // A RUNNING row this old is usually a dead process; the AI service marks it failed
    stubLatestRun(latestRun("0", 40));
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertEquals(RUN_ID, processAsOwner().getForecastRunId());
    aiServer.verify();
  }

  @Test
  void process_Success_WhenLatestRunHasNoStartTime_TC004() {
    ForecastRunResult run = latestRun("1", 0);
    run.setStartedAt(null);
    stubLatestRun(run);
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertEquals(RUN_ID, processAsOwner().getForecastRunId());
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / ROLE
  // =========================================================================

  @ParameterizedTest
  @ValueSource(strings = {"MANAGER", "STAFF"})
  void process_ThrowsInvalidRequestException_WhenRoleIsNotOwner_TC005(String role) {
    expectNoAiCall();

    var ex = assertThrows(InvalidRequestException.class, () -> service.process(role));

    assertEquals("Only the owner can refresh the forecast", ex.getMessage());
    verifyNoInteractions(commonMapper);
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / RUN GAP
  // =========================================================================

  @Test
  void process_ThrowsForecastRunConflictException_WhenRecentRunIsStillRunning_TC006() {
    stubLatestRun(latestRun("0", 5));
    expectNoAiCall();

    var ex = assertThrows(ForecastRunConflictException.class, this::processAsOwner);

    assertEquals("A forecast run is already in progress", ex.getMessage());
    aiServer.verify();
  }

  @ParameterizedTest
  @ValueSource(strings = {"1", "2"})
  void process_ThrowsForecastRunConflictException_WhenRunStartedLessThan30MinutesAgo_TC007(
      String status) {
    stubLatestRun(latestRun(status, 29));
    expectNoAiCall();

    var ex = assertThrows(ForecastRunConflictException.class, this::processAsOwner);

    assertEquals(
        "The forecast was refreshed less than 30 minutes ago, please try again later",
        ex.getMessage());
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / AI SERVICE
  // =========================================================================

  @Test
  void process_ThrowsForecastRunConflictException_WhenAiServiceAnswers409_TC008() {
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.CONFLICT, "{\"code\":\"ER005\",\"message\":\"in progress\"}");

    var ex = assertThrows(ForecastRunConflictException.class, this::processAsOwner);

    assertEquals("A forecast run is already in progress", ex.getMessage());
    aiServer.verify();
  }

  @ParameterizedTest
  @ValueSource(ints = {401, 422, 500, 503})
  void process_ThrowsAiServiceUnavailableException_WhenAiServiceAnswersAnError_TC009(int status) {
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.valueOf(status), "{\"code\":\"ER500\",\"message\":\"error\"}");

    var ex = assertThrows(AiServiceUnavailableException.class, this::processAsOwner);

    assertEquals("AI service answered " + status + " to /api/forecasts/runs", ex.getMessage());
    aiServer.verify();
  }

  @Test
  void process_ThrowsAiServiceUnavailableException_WhenAiServiceCanNotBeReached_TC010() {
    stubLatestRun(null);
    aiServer.expect(requestTo(AI_RUN_URL)).andRespond(withException(new IOException("refused")));

    var ex = assertThrows(AiServiceUnavailableException.class, this::processAsOwner);

    assertEquals("AI service can not be reached", ex.getMessage());
    aiServer.verify();
  }

  @Test
  void process_ThrowsAiServiceUnavailableException_WhenAiResponseHasNoRunId_TC011() {
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.ACCEPTED, "{\"code\":\"S0001\",\"message\":\"ok\"}");

    var ex = assertThrows(AiServiceUnavailableException.class, this::processAsOwner);

    assertEquals("AI service returned no run id", ex.getMessage());
  }

  @Test
  void process_ThrowsAiServiceUnavailableException_WhenAiResponseBodyIsEmpty_TC012() {
    stubLatestRun(null);
    aiServer
        .expect(requestTo(AI_RUN_URL))
        .andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON));

    assertThrows(AiServiceUnavailableException.class, this::processAsOwner);
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / CONFIGURATION
  // =========================================================================

  @ParameterizedTest
  @ValueSource(strings = {"", "  "})
  void process_ThrowsAiServiceUnavailableException_WhenAiKeyIsBlank_TC013(String key) {
    aiProperties.setApiKey(key);
    stubLatestRun(null);
    expectNoAiCall();

    var ex = assertThrows(AiServiceUnavailableException.class, this::processAsOwner);

    assertEquals("AI service URL or key is not configured", ex.getMessage());
    aiServer.verify();
  }

  @Test
  void process_ThrowsAiServiceUnavailableException_WhenAiKeyIsMissing_TC014() {
    aiProperties.setApiKey(null);
    stubLatestRun(null);
    expectNoAiCall();

    assertThrows(AiServiceUnavailableException.class, this::processAsOwner);
    aiServer.verify();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  "})
  void process_ThrowsAiServiceUnavailableException_WhenAiUrlIsBlank_TC015(String url) {
    aiProperties.setBaseUrl(url);
    stubLatestRun(null);
    expectNoAiCall();

    assertThrows(AiServiceUnavailableException.class, this::processAsOwner);
    aiServer.verify();
  }

  @Test
  void process_ThrowsAiServiceUnavailableException_WhenAiUrlIsMissing_TC016() {
    aiProperties.setBaseUrl(null);
    stubLatestRun(null);
    expectNoAiCall();

    assertThrows(AiServiceUnavailableException.class, this::processAsOwner);
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / DATABASE ERRORS
  // =========================================================================

  @Test
  void process_PropagatesDataAccessException_WhenRunLookupFails_TC017() {
    when(commonMapper.findLatestForecastRun(null)).thenThrow(new DataAccessException("db down") {});
    expectNoAiCall();

    assertThrows(DataAccessException.class, this::processAsOwner);
    aiServer.verify();
  }
}
