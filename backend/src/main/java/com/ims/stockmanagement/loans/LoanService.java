package com.ims.stockmanagement.loans;

import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.auth.AppUserRepository;
import com.ims.stockmanagement.catalog.Item;
import com.ims.stockmanagement.catalog.ItemRepository;
import com.ims.stockmanagement.catalog.ItemType;
import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.common.PageResponse;
import com.ims.stockmanagement.events.EventEquipment;
import com.ims.stockmanagement.events.EventEquipmentRepository;
import com.ims.stockmanagement.events.EventRepository;
import com.ims.stockmanagement.events.EventStatus;
import com.ims.stockmanagement.events.InventoryEvent;
import com.ims.stockmanagement.locations.Location;
import com.ims.stockmanagement.locations.LocationRepository;
import com.ims.stockmanagement.stock.StockDtos;
import com.ims.stockmanagement.stock.StockService;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanService {
    private static final List<LoanStatus> OPEN_STATUSES = List.of(LoanStatus.OPEN, LoanStatus.OVERDUE);
    private final LoanRepository loans;
    private final ItemRepository items;
    private final AppUserRepository users;
    private final EventRepository events;
    private final EventEquipmentRepository eventEquipment;
    private final AssetUnitRepository assets;
    private final LocationRepository locations;
    private final StockService stock;

    public LoanService(
            LoanRepository loans,
            ItemRepository items,
            AppUserRepository users,
            EventRepository events,
            EventEquipmentRepository eventEquipment,
            AssetUnitRepository assets,
            LocationRepository locations,
            StockService stock) {
        this.loans = loans;
        this.items = items;
        this.users = users;
        this.events = events;
        this.eventEquipment = eventEquipment;
        this.assets = assets;
        this.locations = locations;
        this.stock = stock;
    }

    @Transactional
    public LoanDtos.LoanResponse create(LoanDtos.CreateRequest request, String actor) {
        if ((request.borrowerUserId() == null) == (request.eventId() == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Specify exactly one borrower user or event.");
        }
        Item item = items.findById(request.itemId())
                .filter(Item::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active item not found."));
        AppUser borrower = request.borrowerUserId() == null ? null : users.findById(request.borrowerUserId())
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enabled borrower not found."));
        InventoryEvent event = request.eventId() == null ? null : events.lockById(request.eventId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found."));
        if (event != null && event.getStatus() == EventStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Loans cannot be added to a closed event.");
        }

        AssetUnit asset = null;
        if (request.assetUnitId() != null) {
            asset = assets.lockById(request.assetUnitId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Asset unit not found."));
            if (!asset.getItem().getId().equals(item.getId()) || item.getType() != ItemType.DURABLE
                    || request.quantity() != 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Asset loans must match one durable item unit.");
            }
            if (asset.getStatus() != AssetStatus.AVAILABLE
                    || loans.existsByAssetUnitIdAndStatusIn(asset.getId(), OPEN_STATUSES)) {
                throw new ApiException(HttpStatus.CONFLICT, "Asset unit already has an open loan.");
            }
        }

        EventEquipment planned = null;
        if (event != null) {
            planned = eventEquipment.lockByEventAndItem(event.getId(), item.getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                            "This item is not in the event equipment plan."));
            if (planned.getPlannedQuantity() - planned.getIssuedQuantity() < request.quantity()) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Loan quantity exceeds the event equipment plan.");
            }
        }

        Location issueLocation = locations.findById(request.issuedFromLocationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Issue location not found."));
        Loan loan = loans.saveAndFlush(new Loan(
                item, asset, request.quantity(), borrower, event, request.dueAt(), issueLocation));
        if (asset != null) {
            asset.checkout();
        }
        if (planned != null) {
            planned.issue(request.quantity());
        }
        stock.issue(new StockDtos.IssueRequest(item.getId(), issueLocation.getId(), request.quantity(),
                Long.toString(loan.getId()), "Loan checkout"), actor);
        return LoanDtos.LoanResponse.from(loan);
    }

    @Transactional
    public LoanDtos.LoanResponse checkIn(long id, LoanDtos.ReturnRequest request, String actor) {
        Loan loan = loans.lockById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan not found."));
        if (loan.getStatus() != LoanStatus.OPEN && loan.getStatus() != LoanStatus.OVERDUE) {
            throw new ApiException(HttpStatus.CONFLICT, "Loan has already been returned.");
        }
        Location returnLocation = request.returnedToLocationId() == null
                ? loan.getIssuedFromLocation()
                : locations.findById(request.returnedToLocationId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Return location not found."));
        String condition = request.condition() == null || request.condition().isBlank()
                ? "GOOD" : request.condition().trim();
        stock.returnStock(new StockDtos.ReturnRequest(loan.getItem().getId(), returnLocation.getId(),
                loan.getQuantity(), Long.toString(loan.getId()), "Loan check-in"), actor);
        loan.checkIn(condition, returnLocation);
        if (loan.getAssetUnit() != null) {
            loan.getAssetUnit().returned(condition);
        }
        if (loan.getEvent() != null) {
            EventEquipment equipment = eventEquipment.lockByEventAndItem(
                    loan.getEvent().getId(), loan.getItem().getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                            "Event equipment plan is missing for this loan."));
            equipment.returned(loan.getQuantity());
        }
        return LoanDtos.LoanResponse.from(loan);
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanDtos.LoanResponse> list(int page, int size) {
        return PageResponse.from(loans.findAllByOrderByIssuedAtDesc(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "issuedAt")))
                .map(LoanDtos.LoanResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanDtos.LoanResponse> overdue(int page, int size) {
        return PageResponse.from(loans.findByStatusInOrderByDueAtAsc(
                List.of(LoanStatus.OVERDUE), PageRequest.of(page, size))
                .map(LoanDtos.LoanResponse::from));
    }

    @Transactional
    public LoanDtos.AssetResponse createAsset(LoanDtos.AssetRequest request) {
        Item item = items.findById(request.itemId())
                .filter(candidate -> candidate.getType() == ItemType.DURABLE && candidate.isActive())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Assets require an active durable item."));
        AssetUnit asset = assets.save(new AssetUnit(item, request.assetTag().trim(), request.condition().trim()));
        return LoanDtos.AssetResponse.from(asset);
    }

    @Transactional(readOnly = true)
    public List<LoanDtos.AssetResponse> assets() {
        return assets.findAll().stream().map(LoanDtos.AssetResponse::from).toList();
    }

    @Transactional
    public int markOverdue() {
        List<Loan> dueLoans = loans.findByStatusInAndDueAtBefore(
                List.of(LoanStatus.OPEN), Instant.now());
        dueLoans.forEach(Loan::markOverdue);
        return dueLoans.size();
    }

}
