package com.ims.stockmanagement.loans;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class LoanDtos {
    private LoanDtos() {
    }

    public record CreateRequest(
            @NotNull Long itemId,
            Long assetUnitId,
            @Positive int quantity,
            Long borrowerUserId,
            Long eventId,
            @NotNull @Future Instant dueAt,
            @NotNull Long issuedFromLocationId) {
    }

    public record ReturnRequest(
            @Size(max = 80) String condition,
            Long returnedToLocationId) {
    }

    public record LoanResponse(
            Long id,
            Long itemId,
            String itemName,
            String sku,
            Long assetUnitId,
            String assetTag,
            int quantity,
            Long borrowerUserId,
            String borrowerName,
            Long eventId,
            String eventName,
            Instant issuedAt,
            Instant dueAt,
            Instant returnedAt,
            String returnCondition,
            LoanStatus status,
            Long issuedFromLocationId,
            Long returnedToLocationId) {
        static LoanResponse from(Loan loan) {
            return new LoanResponse(
                    loan.getId(), loan.getItem().getId(), loan.getItem().getName(), loan.getItem().getSku(),
                    loan.getAssetUnit() == null ? null : loan.getAssetUnit().getId(),
                    loan.getAssetUnit() == null ? null : loan.getAssetUnit().getAssetTag(),
                    loan.getQuantity(),
                    loan.getBorrower() == null ? null : loan.getBorrower().getId(),
                    loan.getBorrower() == null ? null : loan.getBorrower().getFullName(),
                    loan.getEvent() == null ? null : loan.getEvent().getId(),
                    loan.getEvent() == null ? null : loan.getEvent().getName(),
                    loan.getIssuedAt(), loan.getDueAt(), loan.getReturnedAt(),
                    loan.getReturnCondition(), loan.getStatus(),
                    loan.getIssuedFromLocation().getId(),
                    loan.getReturnedToLocation() == null ? null : loan.getReturnedToLocation().getId());
        }
    }

    public record AssetRequest(
            @NotNull Long itemId,
            @Size(max = 100) @jakarta.validation.constraints.NotBlank String assetTag,
            @Size(max = 80) @jakarta.validation.constraints.NotBlank String condition) {
    }

    public record AssetResponse(Long id, Long itemId, String itemName, String assetTag,
            String condition, AssetStatus status) {
        static AssetResponse from(AssetUnit asset) {
            return new AssetResponse(asset.getId(), asset.getItem().getId(), asset.getItem().getName(),
                    asset.getAssetTag(), asset.getCondition(), asset.getStatus());
        }
    }
}
