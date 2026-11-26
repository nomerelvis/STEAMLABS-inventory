package com.ims.stockmanagement.reimbursements;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;
import java.math.BigDecimal;
import java.time.Instant;

public final class ReimbursementDtos {
    private ReimbursementDtos() {
    }

    public record CreateRequest(
            @NotNull Long eventId,
            @NotBlank @Size(max = 160) String claimantName,
            @Size(max = 160) String claimantReference,
            @NotNull ReimbursementCategory category,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency,
            @Size(max = 500) String receiptPath) {
    }

    public record RejectRequest(@NotBlank @Size(max = 500) String reason) {
    }

    public record PaymentRequest(@NotBlank @Size(max = 160) String paymentReference) {
    }

    public record ClaimResponse(
            Long id,
            Long eventId,
            String eventName,
            String claimantName,
            String claimantReference,
            ReimbursementCategory category,
            String amount,
            String currency,
            ReimbursementStatus status,
            Long requestedById,
            Long decidedById,
            Instant requestedAt,
            Instant decidedAt,
            Instant paidAt,
            String rejectionReason,
            String paymentReference,
            String receiptPath) {
        static ClaimResponse from(Reimbursement claim) {
            return new ClaimResponse(claim.getId(), claim.getEvent().getId(), claim.getEvent().getName(),
                    claim.getClaimantName(), claim.getClaimantReference(), claim.getCategory(),
                    claim.getAmount().toPlainString(), claim.getCurrency(), claim.getStatus(),
                    claim.getRequestedBy().getId(),
                    claim.getDecidedBy() == null ? null : claim.getDecidedBy().getId(),
                    claim.getRequestedAt(), claim.getDecidedAt(), claim.getPaidAt(),
                    claim.getRejectionReason(), claim.getPaymentReference(), claim.getReceiptPath());
        }
    }
}
