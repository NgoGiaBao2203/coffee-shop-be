package coffee.api.services.services_implement.revenue;

import coffee.api.constants.ErrorMessage;
import coffee.api.dto.request.revenue.SearchRevenueRequest;
import coffee.api.dto.result.RevenueExportResult;
import coffee.api.dto.result.RevenueResult;
import coffee.api.exceptions.InvalidRequestException;
import coffee.api.mapper.ExportRevenueMapper;
import coffee.api.services.services_implement.revenue.common.RevenueExcelWriter;
import coffee.api.services.services_implement.revenue.common.RevenueFilterResolver;
import coffee.api.services.services_interface.revenue.IExportRevenueService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExportRevenueServiceImpl implements IExportRevenueService {

  private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.BASIC_ISO_DATE;

  private final ExportRevenueMapper exportRevenueMapper;
  private final RevenueFilterResolver revenueFilterResolver;
  private final RevenueExcelWriter revenueExcelWriter;

  @Override
  public RevenueExportResult process(
      SearchRevenueRequest request,
      String currentUserRoleName,
      UUID currentUserShopId,
      UUID currentUserId) {

    // 1. Same role, shop and date rules as the revenue list
    UUID targetShopId =
        revenueFilterResolver.resolveTargetShopId(
            request.getShopId(), currentUserRoleName, currentUserShopId, currentUserId);
    revenueFilterResolver.validateDateRange(request.getStartDate(), request.getEndDate());
    validateExportPeriod(request.getStartDate(), request.getEndDate());
    LocalDateTime startDateTime = revenueFilterResolver.toStartDateTime(request.getStartDate());
    LocalDateTime endDateTime = revenueFilterResolver.toEndDateTime(request.getEndDate());

    // 2. Load every matching paid invoice with its drinks (no pagination)
    List<RevenueResult> rows =
        exportRevenueMapper.getRevenueForExport(
            request.trimmedSearch(),
            targetShopId,
            request.getInvoiceId(),
            startDateTime,
            endDateTime,
            request.getSortBy(),
            request.directionValue(),
            currentUserRoleName,
            currentUserShopId);
    List<RevenueResult> invoices = rows != null ? rows : Collections.emptyList();

    // 3. Build the workbook
    String shopName = targetShopId != null ? exportRevenueMapper.getShopName(targetShopId) : null;
    String preparedBy =
        currentUserId != null ? exportRevenueMapper.getProfileName(currentUserId) : null;
    byte[] content =
        revenueExcelWriter.write(
            invoices,
            new RevenueExcelWriter.ReportInfo(
                request.getStartDate(),
                request.getEndDate(),
                shopName,
                request.trimmedSearch(),
                preparedBy));

    return new RevenueExportResult(buildFileName(request), content);
  }

  /** An export needs both dates and covers at most one year; the on-screen list has no limit. */
  private void validateExportPeriod(LocalDate startDate, LocalDate endDate) {
    if (startDate == null || endDate == null) {
      throw new InvalidRequestException(ErrorMessage.EXPORT_PERIOD_REQUIRED);
    }
    if (!endDate.isBefore(startDate.plusYears(1))) {
      throw new InvalidRequestException(ErrorMessage.EXPORT_PERIOD_TOO_LONG);
    }
  }

  /** e.g. doanh-thu_20261101_20261130.xlsx */
  private String buildFileName(SearchRevenueRequest request) {
    return "doanh-thu_"
        + request.getStartDate().format(FILE_DATE)
        + "_"
        + request.getEndDate().format(FILE_DATE)
        + ".xlsx";
  }
}
