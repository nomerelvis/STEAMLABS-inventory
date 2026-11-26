package com.ims.stockmanagement.catalog;

import com.ims.stockmanagement.common.PageResponse;
import com.ims.stockmanagement.stock.StockDtos;
import com.ims.stockmanagement.stock.StockService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService catalog;
    private final StockService stock;

    public CatalogController(CatalogService catalog, StockService stock) {
        this.catalog = catalog;
        this.stock = stock;
    }

    @GetMapping("/items")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<CatalogDtos.ItemResponse> items(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name,asc") String sort,
            @RequestParam(required = false) String search) {
        return catalog.listItems(page, size, sort, search);
    }

    @GetMapping("/items/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER')")
    public List<StockDtos.StockLevelResponse> lowStock() {
        return stock.lowStock();
    }

    @PostMapping("/items")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.ItemResponse createItem(@Valid @RequestBody CatalogDtos.ItemRequest request) {
        return catalog.createItem(request);
    }

    @GetMapping("/items/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public CatalogDtos.ItemResponse item(@PathVariable long id) {
        return catalog.getItem(id);
    }

    @PutMapping("/items/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    public CatalogDtos.ItemResponse updateItem(
            @PathVariable long id, @Valid @RequestBody CatalogDtos.ItemRequest request) {
        return catalog.updateItem(id, request);
    }

    @PutMapping("/items/{id}/archive")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveItem(@PathVariable long id) {
        catalog.archiveItem(id);
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<CatalogDtos.CategoryResponse> categories(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return catalog.listCategories(page, size);
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.CategoryResponse createCategory(
            @Valid @RequestBody CatalogDtos.CategoryRequest request) {
        return catalog.createCategory(request);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    public CatalogDtos.CategoryResponse updateCategory(
            @PathVariable long id, @Valid @RequestBody CatalogDtos.CategoryRequest request) {
        return catalog.updateCategory(id, request);
    }

    @GetMapping("/suppliers")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<CatalogDtos.SupplierResponse> suppliers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return catalog.listSuppliers(page, size);
    }

    @PostMapping("/suppliers")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.SupplierResponse createSupplier(
            @Valid @RequestBody CatalogDtos.SupplierRequest request) {
        return catalog.createSupplier(request);
    }

    @PutMapping("/suppliers/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    public CatalogDtos.SupplierResponse updateSupplier(
            @PathVariable long id, @Valid @RequestBody CatalogDtos.SupplierRequest request) {
        return catalog.updateSupplier(id, request);
    }

    @GetMapping("/locations")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public PageResponse<CatalogDtos.LocationResponse> locations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return catalog.listLocations(page, size);
    }

    @PostMapping("/locations")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.LocationResponse createLocation(
            @Valid @RequestBody CatalogDtos.LocationRequest request) {
        return catalog.createLocation(request);
    }

    @GetMapping("/locations/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public CatalogDtos.LocationResponse location(@PathVariable long id) {
        return catalog.getLocation(id);
    }

    @PutMapping("/locations/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER')")
    public CatalogDtos.LocationResponse updateLocation(
            @PathVariable long id, @Valid @RequestBody CatalogDtos.LocationRequest request) {
        return catalog.updateLocation(id, request);
    }

    @GetMapping("/locations/{id}/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR')")
    public List<StockDtos.StockLevelResponse> locationStock(@PathVariable long id) {
        return stock.locationStock(id);
    }
}
