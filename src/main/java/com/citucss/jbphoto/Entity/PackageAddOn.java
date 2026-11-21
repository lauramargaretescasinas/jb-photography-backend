package com.citucss.jbphoto.Entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "package_add_ons")
public class PackageAddOn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "add_on_id")
    private Integer addOnId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "package_id", nullable = false)
    private PhotographyPackage photographyPackage;

    @Column(name = "add_on_name", nullable = false)
    private String addOnName;

    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public PackageAddOn() {}

    public Integer getAddOnId() { return addOnId; }
    public void setAddOnId(Integer addOnId) { this.addOnId = addOnId; }

    public PhotographyPackage getPhotographyPackage() { return photographyPackage; }
    public void setPhotographyPackage(PhotographyPackage photographyPackage) { this.photographyPackage = photographyPackage; }

    public String getAddOnName() { return addOnName; }
    public void setAddOnName(String addOnName) { this.addOnName = addOnName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { this.isActive = active; }
}