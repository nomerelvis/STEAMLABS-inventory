package com.ims.stockmanagement.stock;

import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.auth.AppUserRepository;
import com.ims.stockmanagement.catalog.Item;
import com.ims.stockmanagement.catalog.ItemRepository;
import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.common.PageResponse;
import com.ims.stockmanagement.locations.Location;
import com.ims.stockmanagement.locations.LocationRepository;
import com.ims.stockmanagement.notifications.NotificationService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {
    private final ItemRepository items;
    private final LocationRepository locations;
    private final StockLevelRepository levels;
    private final StockMovementRepository movements;
    private final AppUserRepository users;
    private final NotificationService notifications;

    public StockService(
            ItemRepository items,
            LocationRepository locations,
            StockLevelRepository levels,
            StockMovementRepository movements,
            AppUserRepository users,
            NotificationService notifications) {
        this.items = items;
        this.locations = locations;
        this.levels = levels;
        this.movements = movements;
        this.users = users;
        this.notifications = notifications;
    }

    @Transactional
    public StockDtos.MovementResponse receive(StockDtos.ReceiveRequest request, String actor) {
        Item item = lockItem(request.itemId());
        Location destination = lockLocations(List.of(request.locationId())).getFirst();
        StockLevel level = findOrCreate(item, destination);
        level.change(request.quantity());
        notifyIfLowStock(item, level);
        return saveMovement(item, null, destination, MovementType.RECEIVE, request.quantity(),
                null, request.unitCost(), request.referenceId(), request.notes(), actor);
    }

    @Transactional
    public StockDtos.MovementResponse issue(StockDtos.IssueRequest request, String actor) {
        Item item = lockItem(request.itemId());
        Location source = lockLocations(List.of(request.locationId())).getFirst();
        StockLevel level = findOrCreate(item, source);
        level.change(-request.quantity());
        notifyIfLowStock(item, level);
        return saveMovement(item, source, null, MovementType.ISSUE, request.quantity(),
                null, null, request.referenceId(), request.notes(), actor);
    }

    @Transactional
    public StockDtos.MovementResponse returnStock(StockDtos.ReturnRequest request, String actor) {
        Item item = lockItem(request.itemId());
        Location destination = lockLocations(List.of(request.locationId())).getFirst();
        StockLevel level = findOrCreate(item, destination);
        level.change(request.quantity());
        notifyIfLowStock(item, level);
        return saveMovement(item, null, destination, MovementType.RETURN, request.quantity(),
                null, null, request.referenceId(), request.notes(), actor);
    }

    @Transactional
    public StockDtos.MovementResponse adjust(StockDtos.AdjustRequest request, String actor) {
        Item item = lockItem(request.itemId());
        Location location = lockLocations(List.of(request.locationId())).getFirst();
        StockLevel level = findOrCreate(item, location);
        boolean increase = request.direction() == StockDtos.AdjustmentDirection.INCREASE;
        level.change(increase ? request.quantity() : -request.quantity());
        if (!increase) notifyIfLowStock(item, level);
        return saveMovement(item,
                increase ? null : location,
                increase ? location : null,
                MovementType.ADJUST,
                request.quantity(),
                request.direction().name(),
                null,
                request.referenceId(),
                request.reason(),
                actor);
    }

    @Transactional
    public StockDtos.MovementResponse transfer(StockDtos.TransferRequest request, String actor) {
        if (request.fromLocationId().equals(request.toLocationId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Transfer locations must be different.");
        }
        Item item = lockItem(request.itemId());
        List<Location> locked = lockLocations(List.of(request.fromLocationId(), request.toLocationId()));
        Location source = locked.stream().filter(l -> l.getId().equals(request.fromLocationId()))
                .findFirst().orElseThrow();
        Location destination = locked.stream().filter(l -> l.getId().equals(request.toLocationId()))
                .findFirst().orElseThrow();
        StockLevel sourceLevel = findOrCreate(item, source);
        StockLevel destinationLevel = findOrCreate(item, destination);
        sourceLevel.change(-request.quantity());
        destinationLevel.change(request.quantity());
        notifyIfLowStock(item, sourceLevel);
        return saveMovement(item, source, destination, MovementType.TRANSFER, request.quantity(),
                null, null, request.referenceId(), request.notes(), actor);
    }

    @Transactional(readOnly = true)
    public PageResponse<StockDtos.MovementResponse> movements(int page, int size, Long itemId) {
        PageRequest request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = itemId == null
                ? movements.findAll(request)
                : movements.findAllByItemId(itemId, request);
        return PageResponse.from(result.map(StockDtos.MovementResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<StockDtos.StockLevelResponse> levels(int page, int size, Long locationId) {
        PageRequest request = PageRequest.of(page, size, Sort.by("item.name").ascending());
        var result = locationId == null
                ? levels.findAll(request)
                : levels.findAllByLocationId(locationId, request);
        return PageResponse.from(result.map(StockDtos.StockLevelResponse::from));
    }

    @Transactional(readOnly = true)
    public List<StockDtos.StockLevelResponse> locationStock(long locationId) {
        if (!locations.existsById(locationId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Location not found.");
        }
        return levels.findByLocationId(locationId).stream()
                .map(StockDtos.StockLevelResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockDtos.StockLevelResponse> lowStock() {
        return levels.findAll().stream()
                .filter(level -> level.getItem().isActive())
                .filter(level -> level.getQuantity() <= level.getItem().getReorderLevel())
                .map(StockDtos.StockLevelResponse::from)
                .toList();
    }

    private Item lockItem(long itemId) {
        Item item = items.lockById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Item not found."));
        if (!item.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "Archived items cannot have stock movements.");
        }
        return item;
    }

    private List<Location> lockLocations(List<Long> locationIds) {
        List<Long> orderedIds = locationIds.stream().distinct().sorted().toList();
        List<Location> result = new ArrayList<>();
        for (Long locationId : orderedIds) {
            Location location = locations.lockById(locationId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Location not found."));
            if (!location.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, "Inactive locations cannot receive movements.");
            }
            result.add(location);
        }
        return result;
    }

    private StockLevel findOrCreate(Item item, Location location) {
        return levels.lockByItemAndLocation(item.getId(), location.getId())
                .orElseGet(() -> levels.saveAndFlush(new StockLevel(item, location, 0)));
    }

    private void notifyIfLowStock(Item item, StockLevel level) {
        if (level.getQuantity() <= item.getReorderLevel()) {
            notifications.lowStock(item.getName(), item.getSku(), level.getQuantity());
        }
    }

    private StockDtos.MovementResponse saveMovement(
            Item item, Location from, Location to, MovementType type, int quantity,
            String adjustmentDirection, BigDecimal unitCost, String referenceId, String reason, String actor) {
        AppUser performedBy = users.findByUsernameIgnoreCase(actor)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists."));
        StockMovement saved = movements.save(new StockMovement(item, from, to, type, quantity,
                adjustmentDirection, unitCost, referenceId, reason, performedBy));
        return StockDtos.MovementResponse.from(saved);
    }
}
