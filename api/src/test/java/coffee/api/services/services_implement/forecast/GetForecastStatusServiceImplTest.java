package coffee.api.services.services_implement.forecast;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import coffee.api.dto.result.ForecastRunResult;
import coffee.api.mapper.CommonMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

@ExtendWith(MockitoExtension.class)
public class GetForecastStatusServiceImplTest {

  private static final Integer SUCCESS = 1;
  private static final LocalDateTime SUCCESS_FINISHED_AT = LocalDateTime.of(2026, 12, 1, 2, 0, 15);

  @Mock private CommonMapper commonMapper;

  private GetForecastStatusServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new GetForecastStatusServiceImpl(commonMapper);
  }

  // =========================================================================
  // HELPER STUB & VERIFY METHODS
  // =========================================================================

  private ForecastRunResult run(String status, String id, LocalDateTime finishedAt) {
    ForecastRunResult run = new ForecastRunResult();
    run.setForecastRunId(UUID.fromString("00000000-0000-0000-0000-000000000" + id));
    run.setStatus(status);
    run.setAsOf(LocalDate.of(2026, 12, 1));
    run.setHorizonMonths(3);
    run.setSeriesCount(36);
    run.setStartedAt(LocalDateTime.of(2026, 12, 1, 2, 0));
    run.setFinishedAt(finishedAt);
    return run;
  }

  private void stubRuns(ForecastRunResult latest, ForecastRunResult lastSuccess) {
    when(commonMapper.findLatestForecastRun(null)).thenReturn(latest);
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(lastSuccess);
  }

  // =========================================================================
  // SERVICE PROCESS - NORMAL & BUSINESS CASES
  // =========================================================================

  @Test
  void process_Success_WhenLatestRunSucceeded_TC001() {
    ForecastRunResult latest = run("1", "701", SUCCESS_FINISHED_AT);
    stubRuns(latest, latest);

    var response = service.process("OWNER");

    assertEquals("S0001", response.getCode());
    assertEquals("Get forecast status successfully", response.getMessage());
    assertEquals("SUCCESS", response.getLatestRun().getStatus());
    assertEquals(36, response.getLatestRun().getSeriesCount());
    assertEquals(SUCCESS_FINISHED_AT, response.getLastUpdatedAt());
  }

  @Test
  void process_Success_WhenRunIsInProgressAfterAnEarlierSuccess_TC002() {
    stubRuns(run("0", "702", null), run("1", "701", SUCCESS_FINISHED_AT));

    var response = service.process("OWNER");

    assertEquals("RUNNING", response.getLatestRun().getStatus());
    assertNull(response.getLatestRun().getFinishedAt());
    assertEquals(SUCCESS_FINISHED_AT, response.getLastUpdatedAt());
  }

  @Test
  void process_Success_WhenOnlyFailedRunsExist_TC003() {
    ForecastRunResult failed = run("2", "703", SUCCESS_FINISHED_AT);
    failed.setErrorMessage("Training failed, see service logs");
    stubRuns(failed, null);

    var response = service.process("OWNER");

    assertEquals("FAILED", response.getLatestRun().getStatus());
    assertEquals("Training failed, see service logs", response.getLatestRun().getErrorMessage());
    assertNull(response.getLastUpdatedAt());
  }

  @Test
  void process_Success_WhenNoRunExists_TC004() {
    when(commonMapper.findLatestForecastRun(null)).thenReturn(null);

    var response = service.process("OWNER");

    assertEquals("S0001", response.getCode());
    assertEquals("No forecast has been run yet", response.getMessage());
    assertNull(response.getLatestRun());
    assertNull(response.getLastUpdatedAt());
    verify(commonMapper, never()).findLatestForecastRun(SUCCESS);
  }

  @Test
  void process_Success_HidesErrorMessage_WhenManagerViewsFailedRun_TC005() {
    ForecastRunResult failed = run("2", "703", SUCCESS_FINISHED_AT);
    failed.setErrorMessage("psycopg.OperationalError: connection refused");
    stubRuns(failed, run("1", "701", SUCCESS_FINISHED_AT));

    var response = service.process("MANAGER");

    assertEquals("FAILED", response.getLatestRun().getStatus());
    assertNull(response.getLatestRun().getErrorMessage());
    assertEquals(SUCCESS_FINISHED_AT, response.getLastUpdatedAt());
  }

  @Test
  void process_Success_KeepsRawStatus_WhenStatusIsUnknown_TC006() {
    stubRuns(run("9", "704", null), null);

    var response = service.process("OWNER");

    assertEquals("9", response.getLatestRun().getStatus());
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / DATABASE ERRORS
  // =========================================================================

  @Test
  void process_PropagatesDataAccessException_WhenRunLookupFails_TC007() {
    when(commonMapper.findLatestForecastRun(null)).thenThrow(new DataAccessException("db down") {});

    assertThrows(DataAccessException.class, () -> service.process("OWNER"));
    verify(commonMapper, never()).findLatestForecastRun(SUCCESS);
  }
}
