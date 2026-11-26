package com.ims.stockmanagement.stock;

import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.catalog.Item;
import com.ims.stockmanagement.locations.Location;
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
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stock_movement")
public class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_location_id")
    private Location fromLocation;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_location_id")
    private Location toLocation;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private MovementType type;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "adjustment_direction", length = 16)
    private String adjustmentDirection;
    @Column(name = "unit_cost", precision = 12, scale = 2)
    private BigDecimal unitCost;
    @Column(name = "reference_id", length = 100)
    private String referenceId;
    @Column(length = 500)
    private String reason;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performed_by", nullable = false)
    private AppUser performedBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StockMovement() {
    }

    public StockMovement(Item item, Location fromLocation, Location toLocation, MovementType type,
            int quantity, String adjustmentDirection, BigDecimal unitCost,
            String referenceId, String reason, AppUser performedBy) {
        this.item = item;
        this.fromLocation = fromLocation;
        this.toLocation = toLocation;
        this.type = type;
        this.quantity = quantity;
        this.adjustmentDirection = adjustmentDirection;
        this.unitCost = unitCost;
        this.referenceId = referenceId;
        this.reason = reason;
        this.performedBy = performedBy;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public Location getFromLocation() { return fromLocation; }
    public Location getToLocation() { return toLocation; }
    public MovementType getType() { return type; }
    public int getQuantity() { return quantity; }
    public String getAdjustmentDirection() { return adjustmentDirection; }
    public BigDecimal getUnitCost() { return unitCost; }
    public String getReferenceId() { return referenceId; }
    public String getReason() { return reason; }
    public AppUser getPerformedBy() { return performedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
