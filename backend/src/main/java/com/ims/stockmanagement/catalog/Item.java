package com.ims.stockmanagement.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "item")
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(nullable = false, unique = true, length = 80)
    private String sku;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ItemType type;
    @Column(nullable = false, length = 40)
    private String unit;
    @Column(name = "reorder_level", nullable = false)
    private int reorderLevel;
    @Column(name = "photo_path", length = 500)
    private String photoPath;
    @Column(nullable = false)
    private boolean active = true;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Item() {
    }

    public Item(String name, String sku, ItemType type, String unit, int reorderLevel,
            String photoPath, Category category, Supplier supplier) {
        this.name = name;
        this.sku = sku;
        this.type = type;
        this.unit = unit;
        this.reorderLevel = reorderLevel;
        this.photoPath = photoPath;
        this.category = category;
        this.supplier = supplier;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getSku() { return sku; }
    public ItemType getType() { return type; }
    public String getUnit() { return unit; }
    public int getReorderLevel() { return reorderLevel; }
    public String getPhotoPath() { return photoPath; }
    public boolean isActive() { return active; }
    public Category getCategory() { return category; }
    public Supplier getSupplier() { return supplier; }
    public void update(String name, String sku, ItemType type, String unit, int reorderLevel,
            String photoPath, Category category, Supplier supplier) {
        this.name = name;
        this.sku = sku;
        this.type = type;
        this.unit = unit;
        this.reorderLevel = reorderLevel;
        this.photoPath = photoPath;
        this.category = category;
        this.supplier = supplier;
    }
    public void archive() { active = false; }
}
