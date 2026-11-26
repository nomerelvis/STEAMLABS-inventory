package com.ims.stockmanagement.loans;

import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.catalog.Item;
import com.ims.stockmanagement.events.InventoryEvent;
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
import java.time.Instant;

@Entity
@Table(name = "inventory_loan")
public class Loan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_unit_id")
    private AssetUnit assetUnit;
    @Column(nullable = false)
    private int quantity;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "borrower_user_id")
    private AppUser borrower;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private InventoryEvent event;
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;
    @Column(name = "due_at", nullable = false)
    private Instant dueAt;
    @Column(name = "returned_at")
    private Instant returnedAt;
    @Column(name = "return_condition", length = 80)
    private String returnCondition;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private LoanStatus status = LoanStatus.OPEN;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issued_from_location_id", nullable = false)
    private Location issuedFromLocation;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "returned_to_location_id")
    private Location returnedToLocation;

    protected Loan() {
    }

    public Loan(Item item, AssetUnit assetUnit, int quantity, AppUser borrower, InventoryEvent event,
            Instant dueAt, Location issuedFromLocation) {
        this.item = item;
        this.assetUnit = assetUnit;
        this.quantity = quantity;
        this.borrower = borrower;
        this.event = event;
        this.dueAt = dueAt;
        this.issuedFromLocation = issuedFromLocation;
    }

    @PrePersist
    void onCreate() { issuedAt = Instant.now(); }

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public AssetUnit getAssetUnit() { return assetUnit; }
    public int getQuantity() { return quantity; }
    public AppUser getBorrower() { return borrower; }
    public InventoryEvent getEvent() { return event; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getDueAt() { return dueAt; }
    public Instant getReturnedAt() { return returnedAt; }
    public String getReturnCondition() { return returnCondition; }
    public LoanStatus getStatus() { return status; }
    public Location getIssuedFromLocation() { return issuedFromLocation; }
    public Location getReturnedToLocation() { return returnedToLocation; }
    public void markOverdue() { if (status == LoanStatus.OPEN) status = LoanStatus.OVERDUE; }
    public void checkIn(String condition, Location location) {
        returnedAt = Instant.now();
        returnCondition = condition;
        returnedToLocation = location;
        status = LoanStatus.RETURNED;
    }
}
