package com.ims.stockmanagement.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "inventory_event")
public class InventoryEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 180)
    private String name;
    @Column(nullable = false, length = 80)
    private String type;
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;
    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;
    @Column(nullable = false, length = 180)
    private String venue;
    @Column(length = 120)
    private String county;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private EventStatus status = EventStatus.PLANNED;
    @Column(nullable = false, length = 160)
    private String organiser;
    @Version
    private long version;

    protected InventoryEvent() {
    }

    public InventoryEvent(String name, String type, Instant startsAt, Instant endsAt,
            String venue, String county, String organiser) {
        this.name = name;
        this.type = type;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.venue = venue;
        this.county = county;
        this.organiser = organiser;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getVenue() { return venue; }
    public String getCounty() { return county; }
    public EventStatus getStatus() { return status; }
    public String getOrganiser() { return organiser; }
    public void update(String name, String type, Instant startsAt, Instant endsAt,
            String venue, String county, String organiser) {
        this.name = name;
        this.type = type;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.venue = venue;
        this.county = county;
        this.organiser = organiser;
    }
    public void start() { status = EventStatus.RUNNING; }
    public void close() { status = EventStatus.CLOSED; }
}
