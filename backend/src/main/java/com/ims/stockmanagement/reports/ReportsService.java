package com.ims.stockmanagement.reports;

import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.events.EventEquipmentRepository;
import com.ims.stockmanagement.events.EventRepository;
import com.ims.stockmanagement.events.EventStatus;
import com.ims.stockmanagement.loans.LoanRepository;
import com.ims.stockmanagement.loans.LoanStatus;
import com.ims.stockmanagement.notifications.NotificationRepository;
import com.ims.stockmanagement.reimbursements.ReimbursementRepository;
import com.ims.stockmanagement.reimbursements.ReimbursementStatus;
import com.ims.stockmanagement.stock.StockLevelRepository;
import com.ims.stockmanagement.catalog.ItemRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportsService {
    private final ItemRepository items;
    private final StockLevelRepository stockLevels;
    private final LoanRepository loans;
    private final EventRepository events;
    private final EventEquipmentRepository eventEquipment;
    private final ReimbursementRepository reimbursements;
    private final NotificationRepository notifications;

    public ReportsService(
            ItemRepository items,
            StockLevelRepository stockLevels,
            LoanRepository loans,
            EventRepository events,
            EventEquipmentRepository eventEquipment,
            ReimbursementRepository reimbursements,
            NotificationRepository notifications) {
        this.items = items;
        this.stockLevels = stockLevels;
        this.loans = loans;
        this.events = events;
        this.eventEquipment = eventEquipment;
        this.reimbursements = reimbursements;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public ReportDtos.DashboardSummary dashboard() {
        return new ReportDtos.DashboardSummary(
                items.countByActiveTrue(),
                stockLevels.findAll().stream()
                        .filter(level -> level.getItem().isActive())
                        .filter(level -> level.getQuantity() <= level.getItem().getReorderLevel())
                        .count(),
                loans.countByStatus(LoanStatus.OVERDUE),
                events.countByStatusAndStartsAtAfter(EventStatus.PLANNED, Instant.now()),
                reimbursements.countByStatus(ReimbursementStatus.REQUESTED),
                notifications.findTop5ByOrderByCreatedAtDesc().stream()
                        .map(notification -> new ReportDtos.NotificationAlert(
                                notification.getId(), notification.getSubject(),
                                notification.getMessage(), notification.getCreatedAt()))
                        .toList());
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.StockRow> stock() {
        return stockLevels.findAll().stream()
                .map(level -> new ReportDtos.StockRow(
                        level.getItem().getId(), level.getItem().getName(), level.getItem().getSku(),
                        level.getLocation().getId(), level.getLocation().getName(), level.getQuantity(),
                        level.getItem().getReorderLevel()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.LoanRow> loans(Instant from, Instant to, LoanStatus status) {
        return loans.findAll().stream()
                .filter(loan -> inRange(loan.getIssuedAt(), from, to))
                .filter(loan -> status == null || loan.getStatus() == status)
                .map(loan -> new ReportDtos.LoanRow(
                        loan.getId(), loan.getItem().getId(), loan.getItem().getName(),
                        loan.getBorrower() == null ? null : loan.getBorrower().getFullName(),
                        loan.getEvent() == null ? null : loan.getEvent().getName(),
                        loan.getQuantity(), loan.getStatus().name(), loan.getIssuedAt(),
                        loan.getDueAt(), loan.getReturnedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.EventEquipmentRow> eventEquipment(long eventId) {
        if (!events.existsById(eventId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Event not found.");
        }
        return eventEquipment.findByEventId(eventId).stream()
                .map(entry -> new ReportDtos.EventEquipmentRow(
                        eventId, entry.getEvent().getName(), entry.getItem().getId(),
                        entry.getItem().getName(), entry.getPlannedQuantity(), entry.getIssuedQuantity(),
                        entry.getReturnedQuantity(), entry.getOutstandingQuantity()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.ClaimRow> reimbursements(
            Instant from, Instant to, ReimbursementStatus status) {
        return reimbursements.findAll().stream()
                .filter(claim -> inRange(claim.getRequestedAt(), from, to))
                .filter(claim -> status == null || claim.getStatus() == status)
                .map(claim -> new ReportDtos.ClaimRow(
                        claim.getId(), claim.getEvent().getId(), claim.getEvent().getName(),
                        claim.getClaimantName(), claim.getCategory().name(),
                        claim.getAmount().toPlainString(), claim.getCurrency(),
                        claim.getStatus().name(), claim.getRequestedAt()))
                .toList();
    }

    private boolean inRange(Instant value, Instant from, Instant to) {
        if (from != null && value.isBefore(from)) return false;
        return to == null || !value.isAfter(to);
    }
}
