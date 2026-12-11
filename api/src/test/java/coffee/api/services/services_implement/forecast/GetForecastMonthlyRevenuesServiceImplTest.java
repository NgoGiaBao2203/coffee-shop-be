package coffee.api.services.services_implement.forecast;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import coffee.api.constants.ErrorMessage;
import coffee.api.constants.ValidationMessage;
import coffee.api.dto.request.forecast.SearchForecastMonthlyRevenuesRequest;
import coffee.api.dto.response.forecast.GetForecastMonthlyRevenuesResponse;
import coffee.api.dto.result.ForecastMonthlyRevenueResult;
import coffee.api.dto.result.ForecastRunResult;
import coffee.api.enums.Roles;
import coffee.api.exceptions.DataNotFoundException;
import coffee.api.exceptions.InvalidRequestException;
import coffee.api.mapper.CommonMapper;
import coffee.api.mapper.CreateInvoiceMapper;
import coffee.api.mapper.GetForecastMonthlyRevenuesMapper;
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
public class GetForecastMonthlyRevenuesServiceImplTest {

  private static final Integer SUCCESS = 1;

  private static final LocalDate AS_OF = LocalDate.of(2026, 12, 1);

  @Mock private GetForecastMonthlyRevenuesMapper getForecastMonthlyRevenuesMapper;
  @Mock private CommonMapper commonMapper;
  @Mock private CreateInvoiceMapper createInvoiceMapper;

  private static ValidatorFactory validatorFactory;
  private static Validator validator;
  private GetForecastMonthlyRevenuesServiceImpl service;
  private SearchForecastMonthlyRevenuesRequest request;
  private ForecastRunResult run;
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
        new GetForecastMonthlyRevenuesServiceImpl(
            getForecastMonthlyRevenuesMapper,
            commonMapper,
            new RevenueFilterResolver(new InvoiceValidator(createInvoiceMapper, commonMapper)));
    forecastRunId = UUID.fromString("00000000-0000-0000-0000-000000000901");
    shopId = UUID.fromString("00000000-0000-0000-0000-000000000902");
    otherShopId = UUID.fromString("00000000-0000-0000-0000-000000000903");
    userId = UUID.fromString("00000000-0000-0000-0000-000000000904");
    request = new SearchForecastMonthlyRevenuesRequest();

    run = new ForecastRunResult();
    run.setForecastRunId(forecastRunId);
    run.setStatus("1");
    run.setAsOf(AS_OF);
    run.setFinishedAt(LocalDateTime.of(2026, 12, 1, 2, 0, 15));
  }

  // =========================================================================
  // HELPER STUB & VERIFY METHODS
  // =========================================================================

  private ForecastMonthlyRevenueResult monthlyRevenue(
      int month, String valueType, String revenue, boolean partial) {
    ForecastMonthlyRevenueResult monthlyRevenue = new ForecastMonthlyRevenueResult();
    monthlyRevenue.setMonthStart(LocalDate.of(2026, month, 1));
    monthlyRevenue.setValueType(valueType);
    monthlyRevenue.setRevenue(new BigDecimal(revenue));
    monthlyRevenue.setIsPartial(partial);
    return monthlyRevenue;
  }

  private List<ForecastMonthlyRevenueResult> chartMonthlyRevenues() {
    return new ArrayList<>(
        List.of(
            monthlyRevenue(11, "0", "4120000.00", false),
            monthlyRevenue(12, "0", "1500000.00", true),
            monthlyRevenue(12, "1", "3380000.00", false)));
  }

  private void stubShopPermission(UUID shop, String role) {
    when(commonMapper.checkShopExisted(shop)).thenReturn(true);
    if (!Roles.OWNER.getValue().equals(role)) {
      when(commonMapper.checkShopIdIsExisted(userId, shop)).thenReturn(true);
    }
  }

  private void stubMonthlyRevenues(
      String role, UUID target, String drinkKey, List<ForecastMonthlyRevenueResult> rows) {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastMonthlyRevenuesMapper.getForecastMonthlyRevenues(
            forecastRunId, AS_OF, target, drinkKey, role, shopId))
        .thenReturn(rows);
  }

  private GetForecastMonthlyRevenuesResponse process(String role) {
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
  void process_Success_LabelsValueTypes_WhenOwnerRequestsWholeChain_TC001() {
    stubMonthlyRevenues("OWNER", null, null, chartMonthlyRevenues());

    var response = process("OWNER");

    assertEquals("S0001", response.getCode());
    assertEquals("Get forecast monthly revenues successfully", response.getMessage());
    assertEquals(forecastRunId, response.getForecastRunId());
    assertEquals(LocalDate.of(2026, 12, 1), response.getAsOf());
    assertEquals(LocalDateTime.of(2026, 12, 1, 2, 0, 15), response.getLastUpdatedAt());
    assertNull(response.getShopId());
    assertNull(response.getDrinkKey());
    assertEquals(
        List.of("ACTUAL", "ACTUAL", "FORECAST"),
        response.getItems().stream().map(ForecastMonthlyRevenueResult::getValueType).toList());
    assertTrue(response.getItems().get(1).getIsPartial());
    verify(commonMapper, never()).checkShopExisted(any());
  }

  @Test
  void process_Success_WhenOwnerRequestsOneItemOfAShop_TC002() {
    request.setShopId(otherShopId);
    request.setDrinkKey("latte");
    stubShopPermission(otherShopId, "OWNER");
    stubMonthlyRevenues("OWNER", otherShopId, "latte", chartMonthlyRevenues());

    var response = process("OWNER");

    assertEquals(otherShopId, response.getShopId());
    assertEquals("latte", response.getDrinkKey());
    assertEquals(3, response.getItems().size());
  }

  @ParameterizedTest
  @ValueSource(strings = {"none", "other"})
  void process_Success_UsesAssignedShop_WhenManagerRequestsAnyShop_TC003(String requested) {
    request.setShopId("other".equals(requested) ? otherShopId : null);
    stubShopPermission(shopId, "MANAGER");
    stubMonthlyRevenues("MANAGER", shopId, null, chartMonthlyRevenues());

    var response = process("MANAGER");

    assertEquals(shopId, response.getShopId());
    assertEquals(3, response.getItems().size());
  }

  @ParameterizedTest
  @ValueSource(strings = {"  Cà Phê   Sữa ", "CÀ PHÊ SỮA", "cà phê sữa"})
  void process_Success_NormalizesDrinkKeyLikeTheAiService_TC004(String drinkKey) {
    request.setDrinkKey(drinkKey);
    stubMonthlyRevenues("OWNER", null, "cà phê sữa", chartMonthlyRevenues());

    var response = process("OWNER");

    assertEquals("cà phê sữa", response.getDrinkKey());
  }

  @Test
  void process_Success_NormalizesDecomposedVietnameseToNfc_TC005() {
    request.setDrinkKey("Cà phê");
    stubMonthlyRevenues("OWNER", null, "cà phê", chartMonthlyRevenues());

    var response = process("OWNER");

    assertEquals("cà phê", response.getDrinkKey());
  }

  @Test
  void process_Success_TreatsBlankDrinkKeyAsEveryItem_TC006() {
    request.setDrinkKey("   ");
    stubMonthlyRevenues("OWNER", null, null, chartMonthlyRevenues());

    var response = process("OWNER");

    assertNull(response.getDrinkKey());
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
    verifyNoInteractions(getForecastMonthlyRevenuesMapper);
  }

  @Test
  void process_Success_ReturnsEmpty_WhenDrinkHasNoMonthlyRevenues_TC008() {
    request.setDrinkKey("bạc xỉu");
    stubMonthlyRevenues("OWNER", null, "bạc xỉu", List.of());

    var response = process("OWNER");

    assertEquals("No forecast monthly revenues found", response.getMessage());
    assertTrue(response.getItems().isEmpty());
    assertEquals(forecastRunId, response.getForecastRunId());
  }

  @Test
  void process_Success_ReturnsEmptyList_WhenMapperReturnsNull_TC009() {
    stubMonthlyRevenues("OWNER", null, null, null);

    var response = process("OWNER");

    assertTrue(response.getItems().isEmpty());
    assertEquals("No forecast monthly revenues found", response.getMessage());
  }

  @Test
  void process_Success_KeepsRawValueType_WhenValueTypeIsUnknown_TC010() {
    stubMonthlyRevenues(
        "OWNER", null, null, new ArrayList<>(List.of(monthlyRevenue(1, "7", "1.00", false))));

    var response = process("OWNER");

    assertEquals("7", response.getItems().getFirst().getValueType());
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / SHOP & ROLE
  // =========================================================================

  @Test
  void process_ThrowsInvalidRequestException_WhenRoleIsStaff_TC011() {
    var ex = assertThrows(InvalidRequestException.class, () -> process("STAFF"));

    assertEquals("You do not have permission to access revenue forecasts", ex.getMessage());
    verify(commonMapper, never()).findLatestForecastRun(any());
    verifyNoInteractions(getForecastMonthlyRevenuesMapper);
  }

  @Test
  void process_ThrowsInvalidRequestException_WhenManagerHasNoShop_TC012() {
    var ex =
        assertThrows(
            InvalidRequestException.class, () -> service.process(request, "MANAGER", null, userId));

    assertEquals(ErrorMessage.USER_NOT_ASSIGNED_TO_SHOP, ex.getMessage());
    verifyNoInteractions(getForecastMonthlyRevenuesMapper);
  }

  @Test
  void process_ThrowsDataNotFoundException_WhenRequestedShopDoesNotExist_TC013() {
    request.setShopId(otherShopId);
    when(commonMapper.checkShopExisted(otherShopId)).thenReturn(false);

    var ex = assertThrows(DataNotFoundException.class, () -> process("OWNER"));

    assertEquals(otherShopId, ex.getId());
    verifyNoInteractions(getForecastMonthlyRevenuesMapper);
  }

  @Test
  void process_ThrowsInvalidRequestException_WhenManagerIsNotMemberOfShop_TC014() {
    when(commonMapper.checkShopExisted(shopId)).thenReturn(true);
    when(commonMapper.checkShopIdIsExisted(userId, shopId)).thenReturn(false);

    var ex = assertThrows(InvalidRequestException.class, () -> process("MANAGER"));

    assertEquals(ErrorMessage.SHOP_ACCESS_DENIED, ex.getMessage());
    verifyNoInteractions(getForecastMonthlyRevenuesMapper);
  }

  // =========================================================================
  // SERVICE PROCESS - ABNORMAL / DATABASE ERRORS
  // =========================================================================

  @Test
  void process_PropagatesDataAccessException_WhenMonthlyRevenuesQueryFails_TC015() {
    when(commonMapper.findLatestForecastRun(SUCCESS)).thenReturn(run);
    when(getForecastMonthlyRevenuesMapper.getForecastMonthlyRevenues(
            forecastRunId, AS_OF, null, null, "OWNER", shopId))
        .thenThrow(new DataAccessException("db down") {});

    assertThrows(DataAccessException.class, () -> process("OWNER"));
  }

  // =========================================================================
  // REQUEST BEAN VALIDATION - NORMAL CASES
  // =========================================================================

  @ParameterizedTest
  @ValueSource(strings = {"latte", "Cà phê sữa đá", "Trà đào (L)", "Bánh mì & cà phê", ""})
  void requestValidation_Success_WhenDrinkKeyIsTextOrBlank_TC016(String drinkKey) {
    request.setDrinkKey(drinkKey);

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
  void requestValidation_ReportsSizeMax_WhenDrinkKeyIsTooLong_TC018() {
    request.setDrinkKey("a".repeat(101));

    assertSingleViolation("drinkKey", ValidationMessage.SIZE_MAX);
  }

  @ParameterizedTest
  @ValueSource(strings = {"latte%", "<script>", "latte;drop", "trà_sữa"})
  void requestValidation_ReportsSpecialCharacters_WhenDrinkKeyHasForbiddenSymbol_TC019(
      String drinkKey) {
    request.setDrinkKey(drinkKey);

    assertSingleViolation("drinkKey", ValidationMessage.SPECIAL_CHARACTERS);
  }
}
