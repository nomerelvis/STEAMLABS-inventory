package com.ims.stockmanagement.stock;

import com.ims.stockmanagement.catalog.Item;
import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.locations.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.springframework.http.HttpStatus;

@Entity
@Table(name = "stock_level")
public class StockLevel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;
    @Column(nullable = false)
    private int quantity;

    protected StockLevel() {
    }

    public StockLevel(Item item, Location location, int quantity) {
        this.item = item;
        this.location = location;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public Location getLocation() { return location; }
    public int getQuantity() { return quantity; }
    public void change(int delta) {
        if (quantity + delta < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient stock for this movement.");
        }
        quantity += delta;
    }
}
