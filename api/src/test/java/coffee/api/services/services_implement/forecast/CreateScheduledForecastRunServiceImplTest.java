package coffee.api.services.services_implement.forecast;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import coffee.api.config.AiServiceConfig;
import coffee.api.config.AiServiceProperties;
import coffee.api.dto.result.ForecastRunResult;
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
public class CreateScheduledForecastRunServiceImplTest {

  private static final String AI_BASE_URL = "http://ai.test";
  private static final String AI_KEY = "test-service-key";
  private static final String AI_RUN_URL = AI_BASE_URL + "/api/forecasts/runs";
  private static final Integer SUCCESS = 1;
  private static final String STARTED_BODY =
      "{\"forecastRunId\":\"00000000-0000-0000-0000-000000000801\",\"status\":\"RUNNING\"}";

  @Mock private CommonMapper commonMapper;

  // Real common helpers (ForecastRunGapChecker, ForecastAiClient); the AI service is faked by
  // MockRestServiceServer
  private MockRestServiceServer aiServer;
  private AiServiceProperties aiProperties;
  private CreateScheduledForecastRunServiceImpl service;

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
        new CreateScheduledForecastRunServiceImpl(
            commonMapper,
            new ForecastRunGapChecker(),
            new ForecastAiClient(builder.build(), aiProperties));
  }

  // =========================================================================
  // HELPER STUB & VERIFY METHODS
  // =========================================================================

  private static LocalDateTime monthStart() {
    return LocalDate.now().withDayOfMonth(1).atStartOfDay();
  }

  private ForecastRunResult run(String status, LocalDateTime startedAt) {
    ForecastRunResult run = new ForecastRunResult();
    run.setForecastRunId(UUID.fromString("00000000-0000-0000-0000-000000000701"));
    run.setStatus(status);
    run.setStartedAt(startedAt);
    return run;
  }

  // Latest successful run last month: this month still needs a run
  private void stubNoSuccessThisMonth() {
    when(commonMapper.findLatestForecastRun(SUCCESS))
        .thenReturn(run("1", monthStart().minusDays(3)));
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

  // =========================================================================
  // SERVICE PROCESS - NORMAL & BUSINESS CASES
  // =========================================================================

  @Test
  void process_Success_StartsRun_WhenNoRunExistsYet_TC001() {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(null);
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  @Test
  void process_Success_StartsRun_WhenLatestSuccessIsFromLastMonth_TC002() {
    // First check of the month, or a catch-up after the backend was down at 02:00 on the 1st
    stubNoSuccessThisMonth();
    stubLatestRun(run("1", monthStart().minusDays(3)));
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  @Test
  void process_Success_RetriesRun_WhenLatestRunFailedMoreThan30MinutesAgo_TC003() {
    stubNoSuccessThisMonth();
    stubLatestRun(run("2", LocalDateTime.now().minusMinutes(61)));
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  @Test
  void process_Success_StartsRun_WhenLatestSuccessHasNoStartTime_TC004() {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run("1", null));
    stubLatestRun(run("1", null));
    expectAiAnswer(HttpStatus.ACCEPTED, STARTED_BODY);

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  @Test
  void process_Success_DoesNothing_WhenThisMonthAlreadyHasSuccessfulRun_TC005() {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run("1", monthStart()));
    expectNoAiCall();

    assertDoesNotThrow(service::process);
    verify(commonMapper, times(1)).findLatestForecastRun(anyInt());
    verifyNoMoreInteractions(commonMapper);
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / RUN GAP
  // =========================================================================

  @ParameterizedTest
  @ValueSource(strings = {"0", "2"})
  void process_Success_WaitsForNextCheck_WhenRunStartedLessThan30MinutesAgo_TC006(String status) {
    stubNoSuccessThisMonth();
    stubLatestRun(run(status, LocalDateTime.now().minusMinutes(10)));
    expectNoAiCall();

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / AI SERVICE
  // =========================================================================

  @Test
  void process_Success_SkipsQuietly_WhenAiServiceAnswers409_TC007() {
    // Another backend instance or a manual refresh already started the run
    stubNoSuccessThisMonth();
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.CONFLICT, "{\"code\":\"ER005\",\"message\":\"in progress\"}");

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  @ParameterizedTest
  @ValueSource(ints = {401, 500})
  void process_Success_LogsAndContinues_WhenAiServiceAnswersAnError_TC008(int status) {
    stubNoSuccessThisMonth();
    stubLatestRun(null);
    expectAiAnswer(HttpStatus.valueOf(status), "{\"code\":\"ER500\",\"message\":\"error\"}");

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  @Test
  void process_Success_LogsAndContinues_WhenAiServiceCanNotBeReached_TC009() {
    stubNoSuccessThisMonth();
    stubLatestRun(null);
    aiServer.expect(requestTo(AI_RUN_URL)).andRespond(withException(new IOException("refused")));

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / CONFIGURATION
  // =========================================================================

  @Test
  void process_Success_LogsAndContinues_WhenAiKeyIsMissing_TC010() {
    aiProperties.setApiKey(null);
    stubNoSuccessThisMonth();
    stubLatestRun(null);
    expectNoAiCall();

    assertDoesNotThrow(service::process);
    aiServer.verify();
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / DATABASE ERRORS
  // =========================================================================

  @Test
  void process_PropagatesDataAccessException_WhenRunLookupFails_TC011() {
    // Spring's scheduler logs the exception and keeps the next hourly check
    when(commonMapper.findLatestForecastRun(SUCCESS))
        .thenThrow(new DataAccessException("db down") {});
    expectNoAiCall();

    assertThrows(DataAccessException.class, service::process);
    aiServer.verify();
  }
}
