package com.ims.stockmanagement.events;

import com.ims.stockmanagement.catalog.Item;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "event_equipment")
public class EventEquipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private InventoryEvent event;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @Column(name = "planned_quantity", nullable = false)
    private int plannedQuantity;
    @Column(name = "issued_quantity", nullable = false)
    private int issuedQuantity;
    @Column(name = "returned_quantity", nullable = false)
    private int returnedQuantity;

    protected EventEquipment() {
    }

    public EventEquipment(InventoryEvent event, Item item, int plannedQuantity) {
        this.event = event;
        this.item = item;
        this.plannedQuantity = plannedQuantity;
    }

    public Long getId() { return id; }
    public InventoryEvent getEvent() { return event; }
    public Item getItem() { return item; }
    public int getPlannedQuantity() { return plannedQuantity; }
    public int getIssuedQuantity() { return issuedQuantity; }
    public int getReturnedQuantity() { return returnedQuantity; }
    public int getOutstandingQuantity() { return issuedQuantity - returnedQuantity; }
    public void updatePlannedQuantity(int quantity) { plannedQuantity = quantity; }
    public void issue(int quantity) { issuedQuantity += quantity; }
    public void returned(int quantity) { returnedQuantity += quantity; }
}
