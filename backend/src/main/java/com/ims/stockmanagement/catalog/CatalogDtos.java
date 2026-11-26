package com.ims.stockmanagement.catalog;

import com.ims.stockmanagement.locations.LocationType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CatalogDtos {
    private CatalogDtos() {
    }

    public record CategoryRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description) {
    }

    public record CategoryResponse(Long id, String name, String description) {
        static CategoryResponse from(Category category) {
            return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
        }
    }

    public record SupplierRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 500) String description,
            @Size(max = 500) String contactDetails) {
    }

    public record SupplierResponse(Long id, String name, String description, String contactDetails) {
        static SupplierResponse from(Supplier supplier) {
            return new SupplierResponse(supplier.getId(), supplier.getName(),
                    supplier.getDescription(), supplier.getContactDetails());
        }
    }

    public record ItemRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 80) String sku,
            @NotNull ItemType type,
            @NotBlank @Size(max = 40) String unit,
            @Min(0) int reorderLevel,
            @Size(max = 500) String photoPath,
            Long categoryId,
            Long supplierId) {
    }

    public record ItemResponse(
            Long id,
            String name,
            String sku,
            ItemType type,
            String unit,
            int reorderLevel,
            String photoPath,
            boolean active,
            Long categoryId,
            String categoryName,
            Long supplierId,
            String supplierName) {
        static ItemResponse from(Item item) {
            return new ItemResponse(item.getId(), item.getName(), item.getSku(), item.getType(),
                    item.getUnit(), item.getReorderLevel(), item.getPhotoPath(), item.isActive(),
                    item.getCategory() == null ? null : item.getCategory().getId(),
                    item.getCategory() == null ? null : item.getCategory().getName(),
                    item.getSupplier() == null ? null : item.getSupplier().getId(),
                    item.getSupplier() == null ? null : item.getSupplier().getName());
        }
    }

    public record LocationRequest(
            @NotBlank @Size(max = 160) String name,
            @NotNull LocationType type,
            @Size(max = 120) String county,
            Boolean active) {
    }

    public record LocationResponse(
            Long id, String name, LocationType type, String county, boolean active) {
        static LocationResponse from(com.ims.stockmanagement.locations.Location location) {
            return new LocationResponse(location.getId(), location.getName(), location.getType(),
                    location.getCounty(), location.isActive());
        }
    }
}
