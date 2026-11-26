package com.ims.stockmanagement.stock;

import com.ims.stockmanagement.common.PageResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stock")
public class StockMovementController {
    private final StockService stock;

    public StockMovementController(StockService stock) {
        this.stock = stock;
    }

    @PostMapping("/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockDtos.MovementResponse receive(
            @Valid @RequestBody StockDtos.ReceiveRequest request, Principal principal) {
        return stock.receive(request, principal.getName());
    }

    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockDtos.MovementResponse issue(
            @Valid @RequestBody StockDtos.IssueRequest request, Principal principal) {
        return stock.issue(request, principal.getName());
    }

    @PostMapping("/return")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockDtos.MovementResponse returnStock(
            @Valid @RequestBody StockDtos.ReturnRequest request, Principal principal) {
        return stock.returnStock(request, principal.getName());
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockDtos.MovementResponse adjust(
            @Valid @RequestBody StockDtos.AdjustRequest request, Principal principal) {
        return stock.adjust(request, principal.getName());
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockDtos.MovementResponse transfer(
            @Valid @RequestBody StockDtos.TransferRequest request, Principal principal) {
        return stock.transfer(request, principal.getName());
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<StockDtos.MovementResponse> movements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long itemId) {
        return stock.movements(page, size, itemId);
    }

    @GetMapping("/levels")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<StockDtos.StockLevelResponse> levels(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long locationId) {
        return stock.levels(page, size, locationId);
    }
}
