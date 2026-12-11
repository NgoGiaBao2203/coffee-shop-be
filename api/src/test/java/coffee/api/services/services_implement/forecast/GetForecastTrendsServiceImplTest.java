package coffee.api.services.services_implement.forecast;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import coffee.api.constants.ErrorMessage;
import coffee.api.constants.ValidationMessage;
import coffee.api.dto.request.forecast.SearchForecastTrendsRequest;
import coffee.api.dto.response.forecast.GetForecastTrendsResponse;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.dto.result.ForecastTrendResult;
import coffee.api.enums.Roles;
import coffee.api.enums.SortDirection;
import coffee.api.exceptions.DataNotFoundException;
import coffee.api.exceptions.InvalidRequestException;
import coffee.api.mapper.CommonMapper;
import coffee.api.mapper.CreateInvoiceMapper;
import coffee.api.mapper.GetForecastTrendsMapper;
import coffee.api.services.services_implement.invoice.common.InvoiceValidator;
import coffee.api.services.services_implement.revenue.common.RevenueFilterResolver;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

@ExtendWith(MockitoExtension.class)
public class GetForecastTrendsServiceImplTest {

  private static final Integer SUCCESS = 1;

  @Mock private GetForecastTrendsMapper getForecastTrendsMapper;
  @Mock private CommonMapper commonMapper;
  @Mock private CreateInvoiceMapper createInvoiceMapper;

  private static ValidatorFactory validatorFactory;
  private static Validator validator;
  private GetForecastTrendsServiceImpl service;
  private SearchForecastTrendsRequest request;
  private ForecastRunResult run;
  private ForecastTrendResult sample;
  private UUID forecastRunId;
  private UUID shopId;
  private UUID otherShopId;
  private UUID userId;

  @BeforeAll
  static void initValidator() {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
  }

  @AfterAll
  static void closeValidator() {
    validatorFactory.close();
  }

  @BeforeEach
  void setUp() {
    service =
        new GetForecastTrendsServiceImpl(
            getForecastTrendsMapper,
            commonMapper,
            new RevenueFilterResolver(new InvoiceValidator(createInvoiceMapper, commonMapper)));
    forecastRunId = UUID.fromString("00000000-0000-0000-0000-000000000801");
    shopId = UUID.fromString("00000000-0000-0000-0000-000000000802");
    otherShopId = UUID.fromString("00000000-0000-0000-0000-000000000803");
    userId = UUID.fromString("00000000-0000-0000-0000-000000000804");
    request = new SearchForecastTrendsRequest();

    run = new ForecastRunResult();
    run.setForecastRunId(forecastRunId);
    run.setStatus("1");
    run.setAsOf(LocalDate.of(2026, 12, 1));
    run.setFinishedAt(LocalDateTime.of(2026, 12, 1, 2, 0, 15));

    sample = new ForecastTrendResult();
    sample.setShopId(shopId);
    sample.setShopName("Coffee Shop - Chi nhánh 1");
    sample.setDrinkKey("latte");
    sample.setDrinkName("Latte");
    sample.setTrend("DOWN");
    sample.setChangePct(new BigDecimal("-18.40"));
    sample.setModel("HYBRID");
    sample.setBacktestWape(new BigDecimal("0.1280"));
  }

  // =========================================================================
  // HELPER STUB & VERIFY METHODS
  // =========================================================================

  private void stubShopPermission(UUID shop, String role) {
    when(commonMapper.checkShopExisted(shop)).thenReturn(true);
    if (!Roles.OWNER.getValue().equals(role)) {
      when(commonMapper.checkShopIdIsExisted(userId, shop)).thenReturn(true);
    }
  }

  private void stubTrends(String role, UUID target, long count, List<ForecastTrendResult> rows) {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastTrendsMapper.countForecastTrendsFiltered(
            forecastRunId, target, null, null, role, shopId))
        .thenReturn(count);
    if (count > 0) {
      when(getForecastTrendsMapper.getForecastTrendsFiltered(
              forecastRunId, target, null, null, "changePct", "ASC", 10, 0, role, shopId))
          .thenReturn(rows);
    }
  }

  private GetForecastTrendsResponse process(String role) {
    return service.process(request, role, shopId, userId);
  }

  private void verifyNoTrendQuery() {
    verify(getForecastTrendsMapper, never())
        .getForecastTrendsFiltered(
            any(), any(), any(), any(), any(), any(), anyInt(), anyInt(), any(), any());
  }

  private void assertRequestValid() {
    var violations = validator.validate(request);
    assertTrue(violations.isEmpty(), violations.toString());
  }

  private void assertSingleViolation(String field, String message) {
    var violations = validator.validate(request);
    assertEquals(1, violations.size(), violations.toString());
    var violation = violations.iterator().next();
    assertEquals(field, violation.getPropertyPath().toString());
    assertEquals(message, violation.getMessage());
  }

  // =========================================================================
  // SERVICE PROCESS - NORMAL & BUSINESS CASES
  // =========================================================================

  @Test
  void process_Success_WhenOwnerRequestsWholeChain_TC001() {
    stubTrends("OWNER", null, 1, List.of(sample));

    var response = process("OWNER");

    assertEquals("S0001", response.getCode());
    assertEquals("Get forecast trends successfully", response.getMessage());
    assertEquals(forecastRunId, response.getForecastRunId());
    assertEquals(LocalDate.of(2026, 12, 1), response.getAsOf());
    assertEquals(LocalDateTime.of(2026, 12, 1, 2, 0, 15), response.getLastUpdatedAt());
    assertEquals("DOWN", response.getItems().getFirst().getTrend());
    assertEquals(1L, response.getPagination().getTotalElements());
    assertEquals(1, response.getPagination().getTotalPages());
    verify(commonMapper, never()).checkShopExisted(any());
  }

  @Test
  void process_Success_WhenOwnerRequestsAShop_TC002() {
    request.setShopId(otherShopId);
    stubShopPermission(otherShopId, "OWNER");
    stubTrends("OWNER", otherShopId, 1, List.of(sample));

    var response = process("OWNER");

    assertEquals(1, response.getItems().size());
    verify(commonMapper, never()).checkShopIdIsExisted(any(), any());
  }

  @ParameterizedTest
  @ValueSource(strings = {"none", "other"})
  void process_Success_UsesAssignedShop_WhenManagerRequestsAnyShop_TC003(String requested) {
    request.setShopId("other".equals(requested) ? otherShopId : null);
    stubShopPermission(shopId, "MANAGER");
    stubTrends("MANAGER", shopId, 1, List.of(sample));

    var response = process("MANAGER");

    assertEquals(1, response.getItems().size());
    verify(getForecastTrendsMapper)
        .countForecastTrendsFiltered(forecastRunId, shopId, null, null, "MANAGER", shopId);
  }

  @ParameterizedTest
  @ValueSource(strings = {"OWNER", "MANAGER"})
  void process_Success_ReturnsEmpty_WhenNoSuccessfulRunExists_TC004(String role) {
    if (Roles.MANAGER.getValue().equals(role)) {
      stubShopPermission(shopId, role);
    }
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(null);

    var response = process(role);

    assertEquals("No forecast is available yet", response.getMessage());
    assertNull(response.getForecastRunId());
    assertNull(response.getLastUpdatedAt());
    assertTrue(response.getItems().isEmpty());
    assertEquals(0L, response.getPagination().getTotalElements());
    assertEquals(0, response.getPagination().getTotalPages());
    verifyNoInteractions(getForecastTrendsMapper);
  }

  @Test
  void process_Success_SkipsListQuery_WhenNothingMatches_TC005() {
    stubTrends("OWNER", null, 0, List.of());

    var response = process("OWNER");

    assertEquals("No forecast trends found", response.getMessage());
    assertTrue(response.getItems().isEmpty());
    assertEquals(forecastRunId, response.getForecastRunId());
    verifyNoTrendQuery();
  }

  @Test
  void process_Success_PassesFiltersSortAndPage_TC006() {
    request.setTrend("UP");
    request.setSearch("  latte ");
    request.setSortBy("drinkName");
    request.setSortDirection(SortDirection.DESC);
    request.setPage(2);
    request.setSize(5);
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastTrendsMapper.countForecastTrendsFiltered(
            forecastRunId, null, "UP", "latte", "OWNER", shopId))
        .thenReturn(6L);
    when(getForecastTrendsMapper.getForecastTrendsFiltered(
            forecastRunId, null, "UP", "latte", "drinkName", "DESC", 5, 5, "OWNER", shopId))
        .thenReturn(List.of(sample));

    var response = process("OWNER");

    assertEquals(2, response.getPagination().getPage());
    assertEquals(5, response.getPagination().getSize());
    assertEquals(2, response.getPagination().getTotalPages());
  }

  @Test
  void process_Success_TreatsBlankFiltersAsNoFilter_TC007() {
    request.setTrend("  ");
    request.setSearch("   ");
    stubTrends("OWNER", null, 1, List.of(sample));

    var response = process("OWNER");

    assertEquals(1, response.getItems().size());
  }

  @Test
  void process_Success_ReturnsEmptyList_WhenMapperReturnsNull_TC008() {
    stubTrends("OWNER", null, 1, null);

    var response = process("OWNER");

    assertTrue(response.getItems().isEmpty());
    assertEquals("No forecast trends found", response.getMessage());
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / SHOP & ROLE
  // =========================================================================

  @Test
  void process_ThrowsInvalidRequestException_WhenRoleIsStaff_TC009() {
    var ex = assertThrows(InvalidRequestException.class, () -> process("STAFF"));

    assertEquals("You do not have permission to access revenue forecasts", ex.getMessage());
    verify(commonMapper, never()).findLatestForecastRun(any());
    verifyNoInteractions(getForecastTrendsMapper);
  }

  @Test
  void process_ThrowsInvalidRequestException_WhenManagerHasNoShop_TC010() {
    var ex =
        assertThrows(
            InvalidRequestException.class, () -> service.process(request, "MANAGER", null, userId));

    assertEquals(ErrorMessage.USER_NOT_ASSIGNED_TO_SHOP, ex.getMessage());
    verifyNoInteractions(getForecastTrendsMapper);
  }

  @Test
  void process_ThrowsDataNotFoundException_WhenRequestedShopDoesNotExist_TC011() {
    request.setShopId(otherShopId);
    when(commonMapper.checkShopExisted(otherShopId)).thenReturn(false);

    var ex = assertThrows(DataNotFoundException.class, () -> process("OWNER"));

    assertEquals(otherShopId, ex.getId());
    verify(commonMapper, never()).findLatestForecastRun(any());
    verifyNoInteractions(getForecastTrendsMapper);
  }

  @Test
  void process_ThrowsInvalidRequestException_WhenManagerIsNotMemberOfShop_TC012() {
    when(commonMapper.checkShopExisted(shopId)).thenReturn(true);
    when(commonMapper.checkShopIdIsExisted(userId, shopId)).thenReturn(false);

    var ex = assertThrows(InvalidRequestException.class, () -> process("MANAGER"));

    assertEquals(ErrorMessage.SHOP_ACCESS_DENIED, ex.getMessage());
    verifyNoInteractions(getForecastTrendsMapper);
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / DATABASE ERRORS
  // =========================================================================

  @Test
  void process_PropagatesDataAccessException_WhenCountFails_TC013() {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastTrendsMapper.countForecastTrendsFiltered(
            forecastRunId, null, null, null, "OWNER", shopId))
        .thenThrow(new DataAccessException("db down") {});

    assertThrows(DataAccessException.class, () -> process("OWNER"));
    verifyNoTrendQuery();
  }

  // =========================================================================
  // REQUEST BEAN VALIDATION - NORMAL CASES
  // =========================================================================

  @Test
  void requestValidation_Success_WhenDefaultsAreUsed_TC014() {
    assertRequestValid();
    assertEquals("changePct", request.getSortBy());
    assertEquals(SortDirection.ASC, request.getSortDirection());
  }

  @ParameterizedTest
  @ValueSource(strings = {"UP", "DOWN", "STABLE", "INSUFFICIENT_DATA", "", "  "})
  void requestValidation_Success_WhenTrendIsKnownOrBlank_TC015(String trend) {
    request.setTrend(trend);

    assertRequestValid();
  }

  @ParameterizedTest
  @ValueSource(strings = {"drinkName", "trend", "changePct", "backtestWape"})
  void requestValidation_Success_WhenSortByIsWhitelisted_TC016(String sortBy) {
    request.setSortBy(sortBy);

    assertRequestValid();
  }

  @Test
  void requestValidation_Success_WhenSizeAndSearchAreAtTheLimit_TC017() {
    request.setSize(100);
    request.setSearch("Cà phê sữa đá - Size L (2)".repeat(3) + "x".repeat(22));

    assertEquals(100, request.getSearch().length());
    assertRequestValid();
  }

  // =========================================================================
  // REQUEST BEAN VALIDATION - ABNORMAL CASES
  // =========================================================================

  @Test
  void requestValidation_ReportsPageMin_WhenPageIsZero_TC018() {
    request.setPage(0);

    assertSingleViolation("page", ValidationMessage.PAGE_MIN);
  }

  @Test
  void requestValidation_ReportsSizeMin_WhenSizeIsZero_TC019() {
    request.setSize(0);

    assertSingleViolation("size", ValidationMessage.SIZE_MIN);
  }

  @Test
  void requestValidation_ReportsSizeMax_WhenSizeIsAboveLimit_TC020() {
    request.setSize(101);

    assertSingleViolation("size", ValidationMessage.SIZE_MAX);
  }

  @Test
  void requestValidation_ReportsSizeMax_WhenSearchIsTooLong_TC021() {
    request.setSearch("a".repeat(101));

    assertSingleViolation("search", ValidationMessage.SIZE_MAX);
  }

  @ParameterizedTest
  @ValueSource(strings = {"latte%", "<script>", "latte;drop", "trà_sữa"})
  void requestValidation_ReportsSpecialCharacters_WhenSearchHasForbiddenSymbol_TC022(
      String search) {
    request.setSearch(search);

    assertSingleViolation("search", ValidationMessage.SPECIAL_CHARACTERS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"up", "RISING", "UP,DOWN", " UP"})
  void requestValidation_ReportsStatusInvalid_WhenTrendIsUnknown_TC023(String trend) {
    request.setTrend(trend);

    assertSingleViolation("trend", ValidationMessage.STATUS_INVALID);
  }

  @Test
  void requestValidation_ReportsSortByInvalid_WhenSortByIsNotWhitelisted_TC024() {
    request.setSortBy("model");

    assertSingleViolation("sortBy", ValidationMessage.SORT_BY_INVALID);
  }

  @Test
  void requestValidation_ReportsFieldRequired_WhenSortByIsNull_TC025() {
    request.setSortBy(null);

    assertSingleViolation("sortBy", ValidationMessage.FIELD_REQUIRED);
  }

  @Test
  void requestValidation_ReportsFieldRequired_WhenSortDirectionIsNull_TC026() {
    request.setSortDirection(null);

    assertSingleViolation("sortDirection", ValidationMessage.FIELD_REQUIRED);
  }
}
