package com.ims.stockmanagement.locations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "location")
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 160)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private LocationType type;
    @Column(length = 120)
    private String county;
    @Column(nullable = false)
    private boolean active = true;

    protected Location() {
    }

    public Location(String name, LocationType type, String county) {
        this.name = name;
        this.type = type;
        this.county = county;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public LocationType getType() { return type; }
    public String getCounty() { return county; }
    public boolean isActive() { return active; }
    public void update(String name, LocationType type, String county, boolean active) {
        this.name = name;
        this.type = type;
        this.county = county;
        this.active = active;
    }
}
