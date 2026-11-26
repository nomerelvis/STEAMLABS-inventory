package com.ims.stockmanagement.catalog;

import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.common.PageResponse;
import com.ims.stockmanagement.locations.Location;
import com.ims.stockmanagement.locations.LocationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    private final ItemRepository items;
    private final CategoryRepository categories;
    private final SupplierRepository suppliers;
    private final LocationRepository locations;

    public CatalogService(
            ItemRepository items,
            CategoryRepository categories,
            SupplierRepository suppliers,
            LocationRepository locations) {
        this.items = items;
        this.categories = categories;
        this.suppliers = suppliers;
        this.locations = locations;
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.ItemResponse> listItems(int page, int size, String sort, String search) {
        PageRequest request = PageRequest.of(page, size, itemSort(sort));
        return PageResponse.from(items.searchActive(
                search == null || search.isBlank() ? null : search.trim(), request)
                .map(CatalogDtos.ItemResponse::from));
    }

    @Transactional(readOnly = true)
    public CatalogDtos.ItemResponse getItem(long id) {
        return CatalogDtos.ItemResponse.from(requireItem(id));
    }

    @Transactional
    public CatalogDtos.ItemResponse createItem(CatalogDtos.ItemRequest request) {
        if (items.existsBySkuIgnoreCase(request.sku())) {
            throw new ApiException(HttpStatus.CONFLICT, "SKU is already in use.");
        }
        return CatalogDtos.ItemResponse.from(items.save(new Item(
                request.name().trim(), request.sku().trim(), request.type(), request.unit().trim(),
                request.reorderLevel(), request.photoPath(), category(request.categoryId()),
                supplier(request.supplierId()))));
    }

    @Transactional
    public CatalogDtos.ItemResponse updateItem(long id, CatalogDtos.ItemRequest request) {
        Item item = requireItem(id);
        if (items.existsBySkuIgnoreCaseAndIdNot(request.sku(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "SKU is already in use.");
        }
        item.update(request.name().trim(), request.sku().trim(), request.type(), request.unit().trim(),
                request.reorderLevel(), request.photoPath(), category(request.categoryId()),
                supplier(request.supplierId()));
        return CatalogDtos.ItemResponse.from(item);
    }

    @Transactional
    public void archiveItem(long id) {
        Item item = requireItem(id);
        item.archive();
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.CategoryResponse> listCategories(int page, int size) {
        return PageResponse.from(categories.findAll(PageRequest.of(page, size, Sort.by("name").ascending()))
                .map(CatalogDtos.CategoryResponse::from));
    }

    @Transactional
    public CatalogDtos.CategoryResponse createCategory(CatalogDtos.CategoryRequest request) {
        if (categories.existsByNameIgnoreCase(request.name())) {
            throw new ApiException(HttpStatus.CONFLICT, "Category name is already in use.");
        }
        return CatalogDtos.CategoryResponse.from(categories.save(
                new Category(request.name().trim(), request.description())));
    }

    @Transactional
    public CatalogDtos.CategoryResponse updateCategory(long id, CatalogDtos.CategoryRequest request) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found."));
        if (categories.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Category name is already in use.");
        }
        category.update(request.name().trim(), request.description());
        return CatalogDtos.CategoryResponse.from(category);
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.SupplierResponse> listSuppliers(int page, int size) {
        return PageResponse.from(suppliers.findAll(PageRequest.of(page, size, Sort.by("name").ascending()))
                .map(CatalogDtos.SupplierResponse::from));
    }

    @Transactional
    public CatalogDtos.SupplierResponse createSupplier(CatalogDtos.SupplierRequest request) {
        if (suppliers.existsByNameIgnoreCase(request.name())) {
            throw new ApiException(HttpStatus.CONFLICT, "Supplier name is already in use.");
        }
        return CatalogDtos.SupplierResponse.from(suppliers.save(
                new Supplier(request.name().trim(), request.description(), request.contactDetails())));
    }

    @Transactional
    public CatalogDtos.SupplierResponse updateSupplier(long id, CatalogDtos.SupplierRequest request) {
        Supplier supplier = suppliers.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Supplier not found."));
        if (suppliers.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Supplier name is already in use.");
        }
        supplier.update(request.name().trim(), request.description(), request.contactDetails());
        return CatalogDtos.SupplierResponse.from(supplier);
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.LocationResponse> listLocations(int page, int size) {
        return PageResponse.from(locations.findAll(PageRequest.of(page, size, Sort.by("name").ascending()))
                .map(CatalogDtos.LocationResponse::from));
    }

    @Transactional(readOnly = true)
    public CatalogDtos.LocationResponse getLocation(long id) {
        return CatalogDtos.LocationResponse.from(location(id));
    }

    @Transactional
    public CatalogDtos.LocationResponse createLocation(CatalogDtos.LocationRequest request) {
        if (locations.existsByNameIgnoreCase(request.name())) {
            throw new ApiException(HttpStatus.CONFLICT, "Location name is already in use.");
        }
        return CatalogDtos.LocationResponse.from(locations.save(
                new Location(request.name().trim(), request.type(), request.county())));
    }

    @Transactional
    public CatalogDtos.LocationResponse updateLocation(long id, CatalogDtos.LocationRequest request) {
        Location location = location(id);
        if (locations.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Location name is already in use.");
        }
        location.update(request.name().trim(), request.type(), request.county(),
                request.active() == null || request.active());
        return CatalogDtos.LocationResponse.from(location);
    }

    private Item requireItem(long id) {
        return items.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Item not found."));
    }

    private Category category(Long id) {
        return id == null ? null : categories.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found."));
    }

    private Supplier supplier(Long id) {
        return id == null ? null : suppliers.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Supplier not found."));
    }

    private Location location(long id) {
        return locations.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Location not found."));
    }

    private Sort itemSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by("name").ascending();
        }
        String[] parts = sort.split(",", 2);
        String field = switch (parts[0]) {
            case "name", "sku", "type", "unit", "reorderLevel", "createdAt" -> parts[0];
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported sort field.");
        };
        Sort.Direction direction = parts.length == 2 && parts[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, field);
    }
}
