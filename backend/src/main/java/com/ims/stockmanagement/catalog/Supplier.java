package com.ims.stockmanagement.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "supplier")
public class Supplier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 160)
    private String name;
    @Column(length = 500)
    private String description;
    @Column(name = "contact_details", length = 500)
    private String contactDetails;

    protected Supplier() {
    }

    public Supplier(String name, String description, String contactDetails) {
        this.name = name;
        this.description = description;
        this.contactDetails = contactDetails;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getContactDetails() { return contactDetails; }
    public void update(String name, String description, String contactDetails) {
        this.name = name;
        this.description = description;
        this.contactDetails = contactDetails;
    }
}
