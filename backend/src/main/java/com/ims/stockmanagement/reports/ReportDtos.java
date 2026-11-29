package com.ims.stockmanagement.reports;

import java.time.Instant;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {
    }

    public record DashboardSummary(
            long totalItems,
            long lowStock,
            long overdueLoans,
            long upcomingEvents,
            long claimsAwaitingApproval,
            List<NotificationAlert> recentAlerts) {
    }

    public record NotificationAlert(Long id, String subject, String message, Instant createdAt) {
    }

    public record StockRow(
            Long itemId, String itemName, String sku,
            Long locationId, String locationName, int quantity, int reorderLevel) {
    }

    public record LoanRow(
            Long loanId, Long itemId, String itemName, String borrower,
            String event, int quantity, String status, Instant issuedAt, Instant dueAt, Instant returnedAt) {
    }

    public record EventEquipmentRow(
            Long eventId, String eventName, Long itemId, String itemName,
            int planned, int issued, int returned, int outstanding) {
    }

    public record ClaimRow(
            Long claimId, Long eventId, String eventName, String claimant,
            String category, String amount, String currency, String status, Instant requestedAt) {
    }
}
