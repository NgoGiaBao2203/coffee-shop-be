package coffee.api.services.services_implement.forecast;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import coffee.api.constants.ErrorMessage;
import coffee.api.constants.ValidationMessage;
import coffee.api.dto.request.forecast.SearchForecastSeriesRequest;
import coffee.api.dto.response.forecast.GetForecastSeriesResponse;
import coffee.api.dto.result.ForecastPointResult;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.Roles;
import coffee.api.exceptions.DataNotFoundException;
import coffee.api.exceptions.InvalidRequestException;
import coffee.api.mapper.CommonMapper;
import coffee.api.mapper.CreateInvoiceMapper;
import coffee.api.mapper.GetForecastSeriesMapper;
import coffee.api.services.services_implement.invoice.common.InvoiceValidator;
import coffee.api.services.services_implement.revenue.common.RevenueFilterResolver;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
public class GetForecastSeriesServiceImplTest {

  private static final Integer SUCCESS = 1;

  private static final LocalDate AS_OF = LocalDate.of(2026, 12, 1);

  @Mock private GetForecastSeriesMapper getForecastSeriesMapper;
  @Mock private CommonMapper commonMapper;
  @Mock private CreateInvoiceMapper createInvoiceMapper;

  private static ValidatorFactory validatorFactory;
  private static Validator validator;
  private GetForecastSeriesServiceImpl service;
  private SearchForecastSeriesRequest request;
  private ForecastRunResult run;
  private UUID runId;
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
        new GetForecastSeriesServiceImpl(
            getForecastSeriesMapper,
            commonMapper,
            new RevenueFilterResolver(new InvoiceValidator(createInvoiceMapper, commonMapper)));
    runId = UUID.fromString("00000000-0000-0000-0000-000000000901");
    shopId = UUID.fromString("00000000-0000-0000-0000-000000000902");
    otherShopId = UUID.fromString("00000000-0000-0000-0000-000000000903");
    userId = UUID.fromString("00000000-0000-0000-0000-000000000904");
    request = new SearchForecastSeriesRequest();

    run = new ForecastRunResult();
    run.setForecastRunId(runId);
    run.setStatus("1");
    run.setAsOf(AS_OF);
    run.setFinishedAt(LocalDateTime.of(2026, 12, 1, 2, 0, 15));
  }

  // =========================================================================
  // HELPER STUB & VERIFY METHODS
  // =========================================================================

  private ForecastPointResult point(int month, String kind, String revenue, boolean partial) {
    ForecastPointResult point = new ForecastPointResult();
    point.setMonth(LocalDate.of(2026, month, 1));
    point.setKind(kind);
    point.setRevenue(new BigDecimal(revenue));
    point.setIsPartial(partial);
    return point;
  }

  private List<ForecastPointResult> chartPoints() {
    return new ArrayList<>(
        List.of(
            point(11, "0", "4120000.00", false),
            point(12, "0", "1500000.00", true),
            point(12, "1", "3380000.00", false)));
  }

  private void stubShopPermission(UUID shop, String role) {
    when(commonMapper.checkShopExisted(shop)).thenReturn(true);
    if (!Roles.OWNER.getValue().equals(role)) {
      when(commonMapper.checkShopIdIsExisted(userId, shop)).thenReturn(true);
    }
  }

  private void stubSeries(
      String role, UUID target, String itemKey, List<ForecastPointResult> rows) {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastSeriesMapper.getForecastSeries(runId, AS_OF, target, itemKey, role, shopId))
        .thenReturn(rows);
  }

  private GetForecastSeriesResponse process(String role) {
    return service.process(request, role, shopId, userId);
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
  void process_Success_LabelsKinds_WhenOwnerRequestsWholeChain_TC001() {
    stubSeries("OWNER", null, null, chartPoints());

    var response = process("OWNER");

    assertEquals("S0001", response.getCode());
    assertEquals("Get forecast series successfully", response.getMessage());
    assertEquals(runId, response.getForecastRunId());
    assertEquals(LocalDate.of(2026, 12, 1), response.getAsOf());
    assertEquals(LocalDateTime.of(2026, 12, 1, 2, 0, 15), response.getLastUpdatedAt());
    assertNull(response.getShopId());
    assertNull(response.getItemKey());
    assertEquals(
        List.of("ACTUAL", "ACTUAL", "FORECAST"),
        response.getItems().stream().map(ForecastPointResult::getKind).toList());
    assertTrue(response.getItems().get(1).getIsPartial());
    verify(commonMapper, never()).checkShopExisted(any());
  }

  @Test
  void process_Success_WhenOwnerRequestsOneItemOfAShop_TC002() {
    request.setShopId(otherShopId);
    request.setItemKey("latte");
    stubShopPermission(otherShopId, "OWNER");
    stubSeries("OWNER", otherShopId, "latte", chartPoints());

    var response = process("OWNER");

    assertEquals(otherShopId, response.getShopId());
    assertEquals("latte", response.getItemKey());
    assertEquals(3, response.getItems().size());
  }

  @ParameterizedTest
  @ValueSource(strings = {"none", "other"})
  void process_Success_UsesAssignedShop_WhenManagerRequestsAnyShop_TC003(String requested) {
    request.setShopId("other".equals(requested) ? otherShopId : null);
    stubShopPermission(shopId, "MANAGER");
    stubSeries("MANAGER", shopId, null, chartPoints());

    var response = process("MANAGER");

    assertEquals(shopId, response.getShopId());
    assertEquals(3, response.getItems().size());
  }

  @ParameterizedTest
  @ValueSource(strings = {"  Cà Phê   Sữa ", "CÀ PHÊ SỮA", "cà phê sữa"})
  void process_Success_NormalizesItemKeyLikeTheAiService_TC004(String itemKey) {
    request.setItemKey(itemKey);
    stubSeries("OWNER", null, "cà phê sữa", chartPoints());

    var response = process("OWNER");

    assertEquals("cà phê sữa", response.getItemKey());
  }

  @Test
  void process_Success_NormalizesDecomposedVietnameseToNfc_TC005() {
    request.setItemKey("Cà phê");
    stubSeries("OWNER", null, "cà phê", chartPoints());

    var response = process("OWNER");

    assertEquals("cà phê", response.getItemKey());
  }

  @Test
  void process_Success_TreatsBlankItemKeyAsEveryItem_TC006() {
    request.setItemKey("   ");
    stubSeries("OWNER", null, null, chartPoints());

    var response = process("OWNER");

    assertNull(response.getItemKey());
  }

  @ParameterizedTest
  @ValueSource(strings = {"OWNER", "MANAGER"})
  void process_Success_ReturnsEmpty_WhenNoSuccessfulRunExists_TC007(String role) {
    if (Roles.MANAGER.getValue().equals(role)) {
      stubShopPermission(shopId, role);
    }
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(null);

    var response = process(role);

    assertEquals("No forecast is available yet", response.getMessage());
    assertNull(response.getForecastRunId());
    assertTrue(response.getItems().isEmpty());
    verifyNoInteractions(getForecastSeriesMapper);
  }

  @Test
  void process_Success_ReturnsEmpty_WhenItemHasNoPoints_TC008() {
    request.setItemKey("bạc xỉu");
    stubSeries("OWNER", null, "bạc xỉu", List.of());

    var response = process("OWNER");

    assertEquals("No forecast series found", response.getMessage());
    assertTrue(response.getItems().isEmpty());
    assertEquals(runId, response.getForecastRunId());
  }

  @Test
  void process_Success_ReturnsEmptyList_WhenMapperReturnsNull_TC009() {
    stubSeries("OWNER", null, null, null);

    var response = process("OWNER");

    assertTrue(response.getItems().isEmpty());
    assertEquals("No forecast series found", response.getMessage());
  }

  @Test
  void process_Success_KeepsRawKind_WhenKindIsUnknown_TC010() {
    stubSeries("OWNER", null, null, new ArrayList<>(List.of(point(1, "7", "1.00", false))));

    var response = process("OWNER");

    assertEquals("7", response.getItems().getFirst().getKind());
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / SHOP & ROLE
  // =========================================================================

  @Test
  void process_ThrowsInvalidRequestException_WhenRoleIsStaff_TC011() {
    var ex = assertThrows(InvalidRequestException.class, () -> process("STAFF"));

    assertEquals("You do not have permission to access revenue forecasts", ex.getMessage());
    verify(commonMapper, never()).findLatestForecastRun(any());
    verifyNoInteractions(getForecastSeriesMapper);
  }

  @Test
  void process_ThrowsInvalidRequestException_WhenManagerHasNoShop_TC012() {
    var ex =
        assertThrows(
            InvalidRequestException.class, () -> service.process(request, "MANAGER", null, userId));

    assertEquals(ErrorMessage.USER_NOT_ASSIGNED_TO_SHOP, ex.getMessage());
    verifyNoInteractions(getForecastSeriesMapper);
  }

  @Test
  void process_ThrowsDataNotFoundException_WhenRequestedShopDoesNotExist_TC013() {
    request.setShopId(otherShopId);
    when(commonMapper.checkShopExisted(otherShopId)).thenReturn(false);

    var ex = assertThrows(DataNotFoundException.class, () -> process("OWNER"));

    assertEquals(otherShopId, ex.getId());
    verifyNoInteractions(getForecastSeriesMapper);
  }

  @Test
  void process_ThrowsInvalidRequestException_WhenManagerIsNotMemberOfShop_TC014() {
    when(commonMapper.checkShopExisted(shopId)).thenReturn(true);
    when(commonMapper.checkShopIdIsExisted(userId, shopId)).thenReturn(false);

    var ex = assertThrows(InvalidRequestException.class, () -> process("MANAGER"));

    assertEquals(ErrorMessage.SHOP_ACCESS_DENIED, ex.getMessage());
    verifyNoInteractions(getForecastSeriesMapper);
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / DATABASE ERRORS
  // =========================================================================

  @Test
  void process_PropagatesDataAccessException_WhenSeriesQueryFails_TC015() {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastSeriesMapper.getForecastSeries(runId, AS_OF, null, null, "OWNER", shopId))
        .thenThrow(new DataAccessException("db down") {});

    assertThrows(DataAccessException.class, () -> process("OWNER"));
  }

  // =========================================================================
  // REQUEST BEAN VALIDATION - NORMAL CASES
  // =========================================================================

  @ParameterizedTest
  @ValueSource(strings = {"latte", "Cà phê sữa đá", "Trà đào (L)", "Bánh mì & cà phê", ""})
  void requestValidation_Success_WhenItemKeyIsTextOrBlank_TC016(String itemKey) {
    request.setItemKey(itemKey);

    assertRequestValid();
  }

  @Test
  void requestValidation_Success_WhenBodyIsEmpty_TC017() {
    assertRequestValid();
  }

  // =========================================================================
  // REQUEST BEAN VALIDATION - ABNORMAL CASES
  // =========================================================================

  @Test
  void requestValidation_ReportsSizeMax_WhenItemKeyIsTooLong_TC018() {
    request.setItemKey("a".repeat(101));

    assertSingleViolation("itemKey", ValidationMessage.SIZE_MAX);
  }

  @ParameterizedTest
  @ValueSource(strings = {"latte%", "<script>", "latte;drop", "trà_sữa"})
  void requestValidation_ReportsSpecialCharacters_WhenItemKeyHasForbiddenSymbol_TC019(
      String itemKey) {
    request.setItemKey(itemKey);

    assertSingleViolation("itemKey", ValidationMessage.SPECIAL_CHARACTERS);
  }
}
