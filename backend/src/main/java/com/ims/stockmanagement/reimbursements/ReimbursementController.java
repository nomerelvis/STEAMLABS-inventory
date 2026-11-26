package com.ims.stockmanagement.reimbursements;

import com.ims.stockmanagement.common.PageResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/reimbursements")
public class ReimbursementController {
    private final ReimbursementService reimbursements;

    public ReimbursementController(ReimbursementService reimbursements) {
        this.reimbursements = reimbursements;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReimbursementDtos.ClaimResponse create(
            @Valid @RequestBody ReimbursementDtos.CreateRequest request, Principal principal) {
        return reimbursements.create(request, principal.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    public PageResponse<ReimbursementDtos.ClaimResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) ReimbursementStatus status,
            @RequestParam(required = false) Long eventId) {
        return reimbursements.list(page, size, status, eventId);
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    public ReimbursementDtos.ClaimResponse approve(@PathVariable long id, Principal principal) {
        return reimbursements.approve(id, principal.getName());
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVENTS_OFFICER')")
    public ReimbursementDtos.ClaimResponse reject(
            @PathVariable long id,
            @Valid @RequestBody ReimbursementDtos.RejectRequest request,
            Principal principal) {
        return reimbursements.reject(id, request, principal.getName());
    }

    @PutMapping("/{id}/mark-paid")
    @PreAuthorize("hasRole('ADMIN')")
    public ReimbursementDtos.ClaimResponse markPaid(
            @PathVariable long id,
            @Valid @RequestBody ReimbursementDtos.PaymentRequest request,
            Principal principal) {
        return reimbursements.markPaid(id, request, principal.getName());
    }
}
