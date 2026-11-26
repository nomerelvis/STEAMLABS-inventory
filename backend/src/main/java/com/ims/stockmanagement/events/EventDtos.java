package com.ims.stockmanagement.events;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class EventDtos {
    private EventDtos() {
    }

    public record EventRequest(
            @NotBlank @Size(max = 180) String name,
            @NotBlank @Size(max = 80) String type,
            @NotNull @FutureOrPresent Instant startsAt,
            @NotNull Instant endsAt,
            @NotBlank @Size(max = 180) String venue,
            @Size(max = 120) String county,
            @NotBlank @Size(max = 160) String organiser,
            EventStatus status) {
    }

    public record EquipmentRequest(@NotNull Long itemId, @Positive int plannedQuantity) {
    }

    public record CloseRequest(Boolean overrideOutstanding, @Size(max = 500) String reason) {
    }

    public record EquipmentResponse(
            Long id, Long itemId, String itemName, String sku,
            int plannedQuantity, int issuedQuantity, int returnedQuantity, int outstandingQuantity) {
        static EquipmentResponse from(EventEquipment equipment) {
            return new EquipmentResponse(equipment.getId(), equipment.getItem().getId(),
                    equipment.getItem().getName(), equipment.getItem().getSku(),
                    equipment.getPlannedQuantity(), equipment.getIssuedQuantity(),
                    equipment.getReturnedQuantity(), equipment.getOutstandingQuantity());
        }
    }

    public record EventResponse(
            Long id, String name, String type, Instant startsAt, Instant endsAt,
            String venue, String county, EventStatus status, String organiser) {
        static EventResponse from(InventoryEvent event) {
            return new EventResponse(event.getId(), event.getName(), event.getType(),
                    event.getStartsAt(), event.getEndsAt(), event.getVenue(),
                    event.getCounty(), event.getStatus(), event.getOrganiser());
        }
    }

    public record EventDetail(EventResponse event, List<EquipmentResponse> equipment) {
    }
}
