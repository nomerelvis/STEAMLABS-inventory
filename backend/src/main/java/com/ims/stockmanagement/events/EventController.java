package com.ims.stockmanagement.events;

import com.ims.stockmanagement.common.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {
    private final EventService events;

    public EventController(EventService events) {
        this.events = events;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<EventDtos.EventResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return events.list(page, size);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public EventDtos.EventResponse create(@Valid @RequestBody EventDtos.EventRequest request) {
        return events.create(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public EventDtos.EventDetail get(@PathVariable long id) {
        return events.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    public EventDtos.EventResponse update(
            @PathVariable long id, @Valid @RequestBody EventDtos.EventRequest request) {
        return events.update(id, request);
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    public EventDtos.EventResponse close(
            @PathVariable long id,
            @Valid @RequestBody(required = false) EventDtos.CloseRequest request,
            Authentication authentication) {
        EventDtos.CloseRequest closeRequest = request == null
                ? new EventDtos.CloseRequest(false, null)
                : request;
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return events.close(id, closeRequest, admin);
    }

    @GetMapping("/{id}/equipment")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public List<EventDtos.EquipmentResponse> equipment(@PathVariable long id) {
        return events.equipment(id);
    }

    @PostMapping("/{id}/equipment")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public EventDtos.EquipmentResponse addEquipment(
            @PathVariable long id, @Valid @RequestBody EventDtos.EquipmentRequest request) {
        return events.addEquipment(id, request);
    }
}
