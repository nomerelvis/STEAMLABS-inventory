package com.ims.stockmanagement.loans;

import com.ims.stockmanagement.catalog.Item;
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
import jakarta.persistence.Table;

@Entity
@Table(name = "asset_unit")
public class AssetUnit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @Column(name = "asset_tag", nullable = false, unique = true, length = 100)
    private String assetTag;
    @Column(name = "condition_name", nullable = false, length = 80)
    private String condition;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private AssetStatus status = AssetStatus.AVAILABLE;

    protected AssetUnit() {
    }

    public AssetUnit(Item item, String assetTag, String condition) {
        this.item = item;
        this.assetTag = assetTag;
        this.condition = condition;
    }

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public String getAssetTag() { return assetTag; }
    public String getCondition() { return condition; }
    public AssetStatus getStatus() { return status; }
    public void checkout() { status = AssetStatus.ON_LOAN; }
    public void returned(String condition) {
        this.condition = condition;
        status = AssetStatus.AVAILABLE;
    }
}
