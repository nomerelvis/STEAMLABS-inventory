package com.ims.stockmanagement.loans;

import com.ims.stockmanagement.common.PageResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class LoanController {
    private final LoanService loans;

    public LoanController(LoanService loans) {
        this.loans = loans;
    }

    @PostMapping("/loans")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanDtos.LoanResponse create(
            @Valid @RequestBody LoanDtos.CreateRequest request, Principal principal) {
        return loans.create(request, principal.getName());
    }

    @PostMapping("/loans/{id}/return")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    public LoanDtos.LoanResponse checkIn(
            @PathVariable long id,
            @Valid @RequestBody(required = false) LoanDtos.ReturnRequest request,
            Principal principal) {
        return loans.checkIn(id, request == null ? new LoanDtos.ReturnRequest(null, null) : request,
                principal.getName());
    }

    @GetMapping("/loans")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<LoanDtos.LoanResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return loans.list(page, size);
    }

    @GetMapping("/loans/overdue")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<LoanDtos.LoanResponse> overdue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return loans.overdue(page, size);
    }

    @GetMapping("/assets")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    public List<LoanDtos.AssetResponse> assets() {
        return loans.assets();
    }

    @PostMapping("/assets")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanDtos.AssetResponse createAsset(@Valid @RequestBody LoanDtos.AssetRequest request) {
        return loans.createAsset(request);
    }
}
