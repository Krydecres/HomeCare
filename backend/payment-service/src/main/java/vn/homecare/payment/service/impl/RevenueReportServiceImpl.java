package vn.homecare.payment.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.payment.dto.request.RevenueReportRequest;
import vn.homecare.payment.dto.response.RevenueReportResponse;
import vn.homecare.payment.repository.LedgerEntryRepository;
import vn.homecare.payment.service.RevenueReportService;

/**
 * Ledger-backed revenue, partner share and tax withholding report + dependency-free OpenXML .xlsx exporter
 * (US-10-013, US-10-014, API-SV11-021, API-SV11-022).
 */
@Service
public class RevenueReportServiceImpl implements RevenueReportService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final LedgerEntryRepository ledgerRepository;
    private final Clock clock;

    public RevenueReportServiceImpl(LedgerEntryRepository ledgerRepository, Clock clock) {
        this.ledgerRepository = ledgerRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public RevenueReportResponse getRevenueReport(RevenueReportRequest request) {
        DateWindow window = resolveWindow(request);
        long grossCaptured = Math.max(
                0L, ledgerRepository.netCreditBalanceForAccount("CASH_CLEARING", window.from(), window.to()) * -1);
        long caregiverPending =
                ledgerRepository.netCreditBalanceForAccount("CAREGIVER_PENDING", window.from(), window.to());
        long caregiverAvail =
                ledgerRepository.netCreditBalanceForAccount("CAREGIVER_AVAILABLE", window.from(), window.to());
        long partnerShare = ledgerRepository.netCreditBalanceForAccount("PARTNER_PENDING", window.from(), window.to())
                + ledgerRepository.netCreditBalanceForAccount("PARTNER_AVAILABLE", window.from(), window.to());
        long platformCommission =
                ledgerRepository.netCreditBalanceForAccount("PLATFORM_COMMISSION", window.from(), window.to());
        long taxWithheld = ledgerRepository.netCreditBalanceForAccount("TAX_PAYABLE", window.from(), window.to());

        return new RevenueReportResponse(
                window.fromDate(),
                window.toDate(),
                window.period(),
                grossCaptured,
                0L,
                caregiverPending + caregiverAvail,
                partnerShare,
                platformCommission,
                taxWithheld,
                0L);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportRevenueXlsx(RevenueReportRequest request) {
        RevenueReportResponse r = getRevenueReport(request);
        String sheetXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                    <row r="1"><c r="A1" t="inlineStr"><is><t>Period</t></is></c><c r="B1" t="inlineStr"><is><t>%s</t></is></c></row>
                    <row r="2"><c r="A2" t="inlineStr"><is><t>Gross Captured (VND)</t></is></c><c r="B2"><v>%d</v></c></row>
                    <row r="3"><c r="A3" t="inlineStr"><is><t>Caregiver Earnings (VND)</t></is></c><c r="B3"><v>%d</v></c></row>
                    <row r="4"><c r="A4" t="inlineStr"><is><t>Partner Hospital Share (VND)</t></is></c><c r="B4"><v>%d</v></c></row>
                    <row r="5"><c r="A5" t="inlineStr"><is><t>Platform Commission (VND)</t></is></c><c r="B5"><v>%d</v></c></row>
                    <row r="6"><c r="A6" t="inlineStr"><is><t>PIT Tax Withheld (VND)</t></is></c><c r="B6"><v>%d</v></c></row>
                  </sheetData>
                </worksheet>
                """.formatted(
                        r.period(),
                        r.grossCapturedVnd(),
                        r.caregiverEarningsVnd(),
                        r.partnerHospitalShareVnd(),
                        r.platformCommissionVnd(),
                        r.taxWithheldVnd());

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ZipOutputStream zos = new ZipOutputStream(baos)) {
            writeZip(zos, "[Content_Types].xml", CONTENT_TYPES_XML);
            writeZip(zos, "_rels/.rels", RELS_XML);
            writeZip(zos, "xl/workbook.xml", WORKBOOK_XML);
            writeZip(zos, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML);
            writeZip(zos, "xl/worksheets/sheet1.xml", sheetXml);
            zos.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to build XLSX export", e);
        }
    }

    private DateWindow resolveWindow(RevenueReportRequest request) {
        LocalDate today = LocalDate.now(clock.withZone(VN_ZONE));
        if (request != null && request.period() != null && !request.period().isBlank()) {
            YearMonth ym = YearMonth.parse(request.period());
            LocalDate fromDate = ym.atDay(1);
            LocalDate toDate = ym.atEndOfMonth();
            return new DateWindow(
                    fromDate,
                    toDate,
                    request.period(),
                    fromDate.atStartOfDay(VN_ZONE).toInstant(),
                    toDate.plusDays(1).atStartOfDay(VN_ZONE).toInstant().minusMillis(1));
        }
        LocalDate fromDate =
                request != null && request.fromDate() != null ? request.fromDate() : today.withDayOfMonth(1);
        LocalDate toDate = request != null && request.toDate() != null ? request.toDate() : today;
        return new DateWindow(
                fromDate,
                toDate,
                YearMonth.from(fromDate).toString(),
                fromDate.atStartOfDay(VN_ZONE).toInstant(),
                toDate.plusDays(1).atStartOfDay(VN_ZONE).toInstant().minusMillis(1));
    }

    private static void writeZip(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private record DateWindow(LocalDate fromDate, LocalDate toDate, String period, Instant from, Instant to) {}

    private static final String CONTENT_TYPES_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
              <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            </Types>
            """;

    private static final String RELS_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
            """;

    private static final String WORKBOOK_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <sheets><sheet name="RevenueReport" sheetId="1" r:id="rId1"/></sheets>
            </workbook>
            """;

    private static final String WORKBOOK_RELS_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            </Relationships>
            """;
}
