package com.ims.stockmanagement.reports;

import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.loans.LoanStatus;
import com.ims.stockmanagement.reimbursements.ReimbursementStatus;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ReportsController {
    private final ReportsService reports;

    public ReportsController(ReportsService reports) {
        this.reports = reports;
    }

    @GetMapping("/dashboard/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER')")
    public ReportDtos.DashboardSummary dashboard() {
        return reports.dashboard();
    }

    @GetMapping("/reports/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER')")
    public ResponseEntity<?> stock(@RequestParam(defaultValue = "json") String format) {
        List<ReportDtos.StockRow> rows = reports.stock();
        return render(format, rows,
                List.of("itemId", "itemName", "sku", "locationId", "locationName", "quantity", "reorderLevel"),
                row -> java.util.Arrays.asList(
                row.itemId(), row.itemName(), row.sku(), row.locationId(),
                row.locationName(), row.quantity(), row.reorderLevel()));
    }

    @GetMapping("/reports/loans")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER')")
    public ResponseEntity<?> loans(
            @RequestParam(defaultValue = "json") String format,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) LoanStatus status) {
        List<ReportDtos.LoanRow> rows = reports.loans(from, to, status);
        return render(format, rows,
                List.of("loanId", "itemId", "itemName", "borrower", "event", "quantity",
                        "status", "issuedAt", "dueAt", "returnedAt"),
                row -> java.util.Arrays.asList(
                row.loanId(), row.itemId(), row.itemName(), row.borrower(), row.event(),
                row.quantity(), row.status(), row.issuedAt(), row.dueAt(), row.returnedAt()));
    }

    @GetMapping("/reports/events/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER')")
    public ResponseEntity<?> event(
            @PathVariable long id, @RequestParam(defaultValue = "json") String format) {
        List<ReportDtos.EventEquipmentRow> rows = reports.eventEquipment(id);
        return render(format, rows,
                List.of("eventId", "eventName", "itemId", "itemName", "planned",
                        "issued", "returned", "outstanding"),
                row -> java.util.Arrays.asList(
                row.eventId(), row.eventName(), row.itemId(), row.itemName(),
                row.planned(), row.issued(), row.returned(), row.outstanding()));
    }

    @GetMapping("/reports/reimbursements")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    public ResponseEntity<?> reimbursements(
            @RequestParam(defaultValue = "json") String format,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) ReimbursementStatus status) {
        List<ReportDtos.ClaimRow> rows = reports.reimbursements(from, to, status);
        return render(format, rows,
                List.of("claimId", "eventId", "eventName", "claimant", "category",
                        "amount", "currency", "status", "requestedAt"),
                row -> java.util.Arrays.asList(
                row.claimId(), row.eventId(), row.eventName(), row.claimant(), row.category(),
                row.amount(), row.currency(), row.status(), row.requestedAt()));
    }

    private <T> ResponseEntity<?> render(
            String format, List<T> rows, List<String> headers, Function<T, List<Object>> columns) {
        if (format.equalsIgnoreCase("json")) {
            return ResponseEntity.ok(rows);
        }
        if (!format.equalsIgnoreCase("csv")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Report format must be json or csv.");
        }
        String header = headers.stream().map(this::csvValue).reduce((a, b) -> a + "," + b).orElse("");
        String body = rows.stream()
                .map(columns)
                .map(row -> row.stream().map(this::csvValue).reduce((a, b) -> a + "," + b).orElse(""))
                .reduce((a, b) -> a + "\r\n" + b)
                .orElse("");
        String csv = body.isEmpty() ? header : header + "\r\n" + body;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=report.csv")
                .contentType(new MediaType("text", "csv"))
                .body(csv);
    }

    private String csvValue(Object value) {
        if (value == null) return "";
        String raw = value.toString();
        int firstMeaningful = 0;
        while (firstMeaningful < raw.length() && Character.isWhitespace(raw.charAt(firstMeaningful))) {
            firstMeaningful++;
        }
        if (firstMeaningful < raw.length()
                && "=+-@".indexOf(raw.charAt(firstMeaningful)) >= 0) {
            raw = "'" + raw;
        }
        return "\"" + raw.replace("\"", "\"\"") + "\"";
    }
}
