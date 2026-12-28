package coffee.api.services.services_implement.revenue.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import coffee.api.dto.result.RevenueResult;
import coffee.api.dto.result.RevenueResult.RevenueItemResult;
import coffee.api.services.services_implement.revenue.common.RevenueExcelWriter.ReportInfo;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Writer cases the export service never sends: a period with one or no date. */
class RevenueExcelWriterTest {

  private static final int PERIOD_ROW = RevenueExcelWriter.SUMMARY_PERIOD_ROW;
  private static final int FIRST_PERIOD_ROW = RevenueExcelWriter.SUMMARY_HEADER_ROW + 1;

  private RevenueExcelWriter writer;

  @BeforeEach
  void setUp() {
    writer = new RevenueExcelWriter();
  }

  // =========================================================================
  // HELPERS
  // =========================================================================

  private RevenueResult invoice(int number, LocalDateTime createdAt, String amount) {
    RevenueResult invoice = new RevenueResult();
    invoice.setInvoiceId(UUID.fromString("00000000-0000-0000-0000-00000000000" + number));
    invoice.setInvoiceCode("IV-000" + number);
    invoice.setShopName("Chi nhánh 1");
    invoice.setStaffName("Nhân viên A");
    invoice.setTableNumber(3);
    invoice.setCreatedAt(createdAt);
    invoice.setTotalAmount(new BigDecimal(amount));
    RevenueItemResult item = new RevenueItemResult();
    item.setInvoiceDetailId(UUID.fromString("00000000-0000-0000-0000-00000000010" + number));
    item.setDrinkName("Cà Phê Sữa");
    item.setSize("M");
    item.setQuantity(1);
    item.setUnitPrice(new BigDecimal(amount));
    item.setItemTotal(new BigDecimal(amount));
    invoice.setItems(new ArrayList<>(List.of(item)));
    return invoice;
  }

  private Sheet summary(Workbook workbook) {
    return workbook.getSheet(RevenueExcelWriter.SHEET_SUMMARY);
  }

  private Workbook write(List<RevenueResult> invoices, LocalDate start, LocalDate end)
      throws IOException {
    byte[] content = writer.write(invoices, new ReportInfo(start, end, null, null, null));
    return new XSSFWorkbook(new ByteArrayInputStream(content));
  }

  private String text(Sheet sheet, int row, int column) {
    return sheet.getRow(row).getCell(column).getStringCellValue();
  }

  /** Value as Excel shows it (month cells as mm/yyyy). */
  private String shown(Sheet sheet, int row, int column) {
    return new DataFormatter().formatCellValue(sheet.getRow(row).getCell(column));
  }

  // =========================================================================
  // WRITE - PERIOD WITHOUT A FULL DATE RANGE
  // =========================================================================

  @Test
  void write_ShowsFromDateAndListsInvoiceMonths_WhenOnlyStartDate_TC001() throws IOException {
    List<RevenueResult> invoices =
        List.of(invoice(1, LocalDateTime.of(2026, 11, 15, 9, 0), "50000"));

    try (Workbook workbook = write(invoices, LocalDate.of(2026, 11, 1), null)) {
      Sheet summary = summary(workbook);
      assertEquals("Kỳ báo cáo: từ 01/11/2026", text(summary, PERIOD_ROW, 0));
      assertEquals("Tháng", text(summary, RevenueExcelWriter.SUMMARY_HEADER_ROW, 1));
      assertEquals("11/2026", shown(summary, FIRST_PERIOD_ROW, 1));
      assertEquals("Tổng cộng", text(summary, FIRST_PERIOD_ROW + 1, 0));
    }
  }

  @Test
  void write_ShowsUntilDateAndListsInvoiceMonths_WhenOnlyEndDate_TC002() throws IOException {
    List<RevenueResult> invoices =
        List.of(invoice(1, LocalDateTime.of(2026, 10, 20, 9, 0), "50000"));

    try (Workbook workbook = write(invoices, null, LocalDate.of(2026, 11, 30))) {
      Sheet summary = summary(workbook);
      assertEquals("Kỳ báo cáo: đến 30/11/2026", text(summary, PERIOD_ROW, 0));
      assertEquals("Tháng", text(summary, RevenueExcelWriter.SUMMARY_HEADER_ROW, 1));
      assertEquals("10/2026", shown(summary, FIRST_PERIOD_ROW, 1));
      assertEquals("Tổng cộng", text(summary, FIRST_PERIOD_ROW + 1, 0));
    }
  }

  @Test
  void write_ShowsAllTimeAndOnlyMonthsWithInvoices_WhenNoDates_TC003() throws IOException {
    List<RevenueResult> invoices =
        List.of(
            invoice(1, LocalDateTime.of(2026, 10, 5, 9, 0), "50000"),
            invoice(2, LocalDateTime.of(2026, 12, 5, 9, 0), "70000"));

    try (Workbook workbook = write(invoices, null, null)) {
      Sheet summary = summary(workbook);
      assertEquals("Kỳ báo cáo: toàn bộ thời gian", text(summary, PERIOD_ROW, 0));
      // November has no invoice, so it is not listed
      assertEquals("10/2026", shown(summary, FIRST_PERIOD_ROW, 1));
      assertEquals("12/2026", shown(summary, FIRST_PERIOD_ROW + 1, 1));
      assertEquals("Tổng cộng", text(summary, FIRST_PERIOD_ROW + 2, 0));
    }
  }
}
