package com.ims.stockmanagement.reimbursements;

import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.events.InventoryEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "reimbursement")
public class Reimbursement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private InventoryEvent event;
    @Column(name = "claimant_name", nullable = false, length = 160)
    private String claimantName;
    @Column(name = "claimant_reference", length = 160)
    private String claimantReference;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReimbursementCategory category;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3)
    private String currency;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ReimbursementStatus status = ReimbursementStatus.REQUESTED;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false)
    private AppUser requestedBy;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private AppUser decidedBy;
    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;
    @Column(name = "decided_at")
    private Instant decidedAt;
    @Column(name = "paid_at")
    private Instant paidAt;
    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;
    @Column(name = "payment_reference", length = 160)
    private String paymentReference;
    @Column(name = "receipt_path", length = 500)
    private String receiptPath;

    protected Reimbursement() {
    }

    public Reimbursement(InventoryEvent event, String claimantName, String claimantReference,
            ReimbursementCategory category, BigDecimal amount, String currency,
            AppUser requestedBy, String receiptPath) {
        this.event = event;
        this.claimantName = claimantName;
        this.claimantReference = claimantReference;
        this.category = category;
        this.amount = amount;
        this.currency = currency;
        this.requestedBy = requestedBy;
        this.receiptPath = receiptPath;
    }

    @PrePersist
    void onCreate() { requestedAt = Instant.now(); }

    public Long getId() { return id; }
    public InventoryEvent getEvent() { return event; }
    public String getClaimantName() { return claimantName; }
    public String getClaimantReference() { return claimantReference; }
    public ReimbursementCategory getCategory() { return category; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public ReimbursementStatus getStatus() { return status; }
    public AppUser getRequestedBy() { return requestedBy; }
    public AppUser getDecidedBy() { return decidedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getPaidAt() { return paidAt; }
    public String getRejectionReason() { return rejectionReason; }
    public String getPaymentReference() { return paymentReference; }
    public String getReceiptPath() { return receiptPath; }

    public void approve(AppUser actor) {
        requireStatus(ReimbursementStatus.REQUESTED);
        status = ReimbursementStatus.APPROVED;
        decidedBy = actor;
        decidedAt = Instant.now();
    }

    public void reject(AppUser actor, String reason) {
        requireStatus(ReimbursementStatus.REQUESTED);
        status = ReimbursementStatus.REJECTED;
        decidedBy = actor;
        decidedAt = Instant.now();
        rejectionReason = reason;
    }

    public void markPaid(AppUser actor, String reference) {
        requireStatus(ReimbursementStatus.APPROVED);
        status = ReimbursementStatus.PAID;
        decidedBy = actor;
        decidedAt = Instant.now();
        paidAt = Instant.now();
        paymentReference = reference;
    }

    private void requireStatus(ReimbursementStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("Invalid reimbursement status transition.");
        }
    }
}
