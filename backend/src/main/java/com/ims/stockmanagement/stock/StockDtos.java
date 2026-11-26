package com.ims.stockmanagement.stock;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.Instant;

public final class StockDtos {
    private StockDtos() {
    }

    public enum AdjustmentDirection {
        INCREASE,
        DECREASE
    }

    public record ReceiveRequest(
            @NotNull Long itemId,
            @NotNull Long locationId,
            @Positive int quantity,
            @PositiveOrZero BigDecimal unitCost,
            String referenceId,
            String notes) {
    }

    public record IssueRequest(
            @NotNull Long itemId,
            @NotNull Long locationId,
            @Positive int quantity,
            String referenceId,
            String notes) {
    }

    public record ReturnRequest(
            @NotNull Long itemId,
            @NotNull Long locationId,
            @Positive int quantity,
            String referenceId,
            String notes) {
    }

    public record AdjustRequest(
            @NotNull Long itemId,
            @NotNull Long locationId,
            @Positive int quantity,
            @NotNull AdjustmentDirection direction,
            @NotBlank String reason,
            String referenceId) {
    }

    public record TransferRequest(
            @NotNull Long itemId,
            @NotNull Long fromLocationId,
            @NotNull Long toLocationId,
            @Positive int quantity,
            String referenceId,
            String notes) {
    }

    public record MovementResponse(
            Long id,
            Long itemId,
            String itemName,
            Long fromLocationId,
            Long toLocationId,
            MovementType type,
            int quantity,
            String adjustmentDirection,
            BigDecimal unitCost,
            String referenceId,
            String reason,
            Long performedById,
            Instant createdAt) {
        static MovementResponse from(StockMovement movement) {
            return new MovementResponse(
                    movement.getId(),
                    movement.getItem().getId(),
                    movement.getItem().getName(),
                    movement.getFromLocation() == null ? null : movement.getFromLocation().getId(),
                    movement.getToLocation() == null ? null : movement.getToLocation().getId(),
                    movement.getType(),
                    movement.getQuantity(),
                    movement.getAdjustmentDirection(),
                    movement.getUnitCost(),
                    movement.getReferenceId(),
                    movement.getReason(),
                    movement.getPerformedBy().getId(),
                    movement.getCreatedAt());
        }
    }

    public record StockLevelResponse(
            Long itemId,
            String itemName,
            String sku,
            Long locationId,
            String locationName,
            int quantity,
            int reorderLevel) {
        static StockLevelResponse from(StockLevel stock) {
            return new StockLevelResponse(
                    stock.getItem().getId(),
                    stock.getItem().getName(),
                    stock.getItem().getSku(),
                    stock.getLocation().getId(),
                    stock.getLocation().getName(),
                    stock.getQuantity(),
                    stock.getItem().getReorderLevel());
        }
    }
}
