package com.ims.stockmanagement.events;

import com.ims.stockmanagement.catalog.Item;
import com.ims.stockmanagement.catalog.ItemRepository;
import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.common.PageResponse;
import com.ims.stockmanagement.loans.LoanRepository;
import com.ims.stockmanagement.loans.LoanStatus;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {
    private final EventRepository events;
    private final EventEquipmentRepository equipment;
    private final ItemRepository items;
    private final LoanRepository loans;

    public EventService(
            EventRepository events,
            EventEquipmentRepository equipment,
            ItemRepository items,
            LoanRepository loans) {
        this.events = events;
        this.equipment = equipment;
        this.items = items;
        this.loans = loans;
    }

    @Transactional(readOnly = true)
    public PageResponse<EventDtos.EventResponse> list(int page, int size) {
        return PageResponse.from(events.findAllByOrderByStartsAtDesc(PageRequest.of(page, size))
                .map(EventDtos.EventResponse::from));
    }

    @Transactional
    public EventDtos.EventResponse create(EventDtos.EventRequest request) {
        validateDates(request.startsAt(), request.endsAt());
        InventoryEvent event = events.save(new InventoryEvent(request.name().trim(), request.type().trim(),
                request.startsAt(), request.endsAt(), request.venue().trim(), request.county(),
                request.organiser().trim()));
        if (request.status() == EventStatus.RUNNING) {
            event.start();
        } else if (request.status() == EventStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Create an event as PLANNED or RUNNING.");
        }
        return EventDtos.EventResponse.from(event);
    }

    @Transactional(readOnly = true)
    public EventDtos.EventDetail get(long id) {
        InventoryEvent event = requireEvent(id);
        List<EventDtos.EquipmentResponse> plannedEquipment = equipment.findByEventId(id).stream()
                .map(EventDtos.EquipmentResponse::from)
                .toList();
        return new EventDtos.EventDetail(EventDtos.EventResponse.from(event), plannedEquipment);
    }

    @Transactional
    public EventDtos.EventResponse update(long id, EventDtos.EventRequest request) {
        InventoryEvent event = lockEvent(id);
        validateDates(request.startsAt(), request.endsAt());
        if (event.getStatus() == EventStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Closed events cannot be updated.");
        }
        event.update(request.name().trim(), request.type().trim(), request.startsAt(), request.endsAt(),
                request.venue().trim(), request.county(), request.organiser().trim());
        if (request.status() == EventStatus.RUNNING) {
            event.start();
        } else if (request.status() == EventStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use the close event action.");
        }
        return EventDtos.EventResponse.from(event);
    }

    @Transactional
    public EventDtos.EventResponse close(long id, EventDtos.CloseRequest request, boolean admin) {
        InventoryEvent event = lockEvent(id);
        if (event.getStatus() == EventStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Event is already closed.");
        }
        boolean hasOutstanding = equipment.findByEventId(id).stream()
                .anyMatch(entry -> entry.getOutstandingQuantity() > 0)
                || loans.existsByEventIdAndStatusIn(id, List.of(LoanStatus.OPEN, LoanStatus.OVERDUE));
        if (hasOutstanding && !Boolean.TRUE.equals(request.overrideOutstanding())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Return all equipment before closing this event.");
        }
        if (hasOutstanding && Boolean.TRUE.equals(request.overrideOutstanding())) {
            if (!admin) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only an Admin can override outstanding equipment.");
            }
            if (request.reason() == null || request.reason().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "An override reason is required.");
            }
        }
        event.close();
        return EventDtos.EventResponse.from(event);
    }

    @Transactional(readOnly = true)
    public List<EventDtos.EquipmentResponse> equipment(long eventId) {
        requireEvent(eventId);
        return equipment.findByEventId(eventId).stream()
                .map(EventDtos.EquipmentResponse::from)
                .toList();
    }

    @Transactional
    public EventDtos.EquipmentResponse addEquipment(long eventId, EventDtos.EquipmentRequest request) {
        InventoryEvent event = lockEvent(eventId);
        if (event.getStatus() == EventStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Equipment cannot be changed on a closed event.");
        }
        Item item = items.findById(request.itemId())
                .filter(Item::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active item not found."));
        EventEquipment current = equipment.lockByEventAndItem(eventId, item.getId()).orElse(null);
        if (current == null) {
            return EventDtos.EquipmentResponse.from(equipment.save(
                    new EventEquipment(event, item, request.plannedQuantity())));
        }
        if (request.plannedQuantity() < current.getIssuedQuantity()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Planned quantity cannot be lower than the quantity already issued.");
        }
        current.updatePlannedQuantity(request.plannedQuantity());
        return EventDtos.EquipmentResponse.from(current);
    }

    private InventoryEvent requireEvent(long id) {
        return events.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found."));
    }

    private InventoryEvent lockEvent(long id) {
        return events.lockById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found."));
    }

    private void validateDates(java.time.Instant startsAt, java.time.Instant endsAt) {
        if (!endsAt.isAfter(startsAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Event end must be after its start.");
        }
    }
}
