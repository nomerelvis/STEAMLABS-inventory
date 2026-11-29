package com.ims.stockmanagement.reimbursements;

import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.auth.AppUserRepository;
import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.common.PageResponse;
import com.ims.stockmanagement.events.EventRepository;
import com.ims.stockmanagement.events.InventoryEvent;
import com.ims.stockmanagement.notifications.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReimbursementService {
    private final ReimbursementRepository claims;
    private final AppUserRepository users;
    private final EventRepository events;
    private final NotificationService notifications;

    public ReimbursementService(
            ReimbursementRepository claims, AppUserRepository users, EventRepository events,
            NotificationService notifications) {
        this.claims = claims;
        this.users = users;
        this.events = events;
        this.notifications = notifications;
    }

    @Transactional
    public ReimbursementDtos.ClaimResponse create(
            ReimbursementDtos.CreateRequest request, String actor) {
        AppUser requester = requireActor(actor);
        InventoryEvent event = events.findById(request.eventId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found."));
        Reimbursement claim = claims.save(new Reimbursement(
                event, request.claimantName().trim(), request.claimantReference(),
                request.category(), request.amount(), request.currency(), requester, request.receiptPath()));
        notifications.claimStatus(requester.getEmail(), claim.getId(), claim.getStatus().name());
        return ReimbursementDtos.ClaimResponse.from(claim);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReimbursementDtos.ClaimResponse> list(
            int page, int size, ReimbursementStatus status, Long eventId) {
        PageRequest request = PageRequest.of(page, size);
        Page<Reimbursement> result;
        if (status != null && eventId != null) {
            result = claims.findByStatusAndEventIdOrderByRequestedAtDesc(status, eventId, request);
        } else if (status != null) {
            result = claims.findByStatusOrderByRequestedAtDesc(status, request);
        } else if (eventId != null) {
            result = claims.findByEventIdOrderByRequestedAtDesc(eventId, request);
        } else {
            result = claims.findAllByOrderByRequestedAtDesc(request);
        }
        return PageResponse.from(result.map(ReimbursementDtos.ClaimResponse::from));
    }

    @Transactional
    public ReimbursementDtos.ClaimResponse approve(long id, String actor) {
        Reimbursement claim = requireClaim(id);
        AppUser user = requireActor(actor);
        ensureNotOwnClaim(claim, user);
        transition(() -> claim.approve(user));
        notifications.claimStatus(claim.getRequestedBy().getEmail(), claim.getId(), claim.getStatus().name());
        return ReimbursementDtos.ClaimResponse.from(claim);
    }

    @Transactional
    public ReimbursementDtos.ClaimResponse reject(
            long id, ReimbursementDtos.RejectRequest request, String actor) {
        Reimbursement claim = requireClaim(id);
        AppUser user = requireActor(actor);
        ensureNotOwnClaim(claim, user);
        transition(() -> claim.reject(user, request.reason().trim()));
        notifications.claimStatus(claim.getRequestedBy().getEmail(), claim.getId(), claim.getStatus().name());
        return ReimbursementDtos.ClaimResponse.from(claim);
    }

    @Transactional
    public ReimbursementDtos.ClaimResponse markPaid(
            long id, ReimbursementDtos.PaymentRequest request, String actor) {
        Reimbursement claim = requireClaim(id);
        AppUser user = requireActor(actor);
        transition(() -> claim.markPaid(user, request.paymentReference().trim()));
        notifications.claimStatus(claim.getRequestedBy().getEmail(), claim.getId(), claim.getStatus().name());
        return ReimbursementDtos.ClaimResponse.from(claim);
    }

    private Reimbursement requireClaim(long id) {
        return claims.lockById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Reimbursement not found."));
    }

    private AppUser requireActor(String username) {
        return users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists."));
    }

    private void ensureNotOwnClaim(Reimbursement claim, AppUser actor) {
        if (claim.getRequestedBy().getId().equals(actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot decide your own reimbursement claim.");
        }
    }

    private void transition(Runnable operation) {
        try {
            operation.run();
        } catch (IllegalStateException exception) {
            throw new ApiException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }
}
