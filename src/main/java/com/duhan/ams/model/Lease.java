package com.duhan.ams.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "leases")
public class Lease {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private User tenant;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_id", nullable = false)
    private Unit unit;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    @Column(nullable = false)
    private boolean active = true;

    private Integer occupantsCount = 1;

    public Long getId() { return id; }
    public User getTenant() { return tenant; }
    public void setTenant(User t) { this.tenant = t; }
    public Unit getUnit() { return unit; }
    public void setUnit(Unit u) { this.unit = u; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate d) { this.startDate = d; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate d) { this.endDate = d; }
    public boolean isActive() { return active; }
    public void setActive(boolean a) { this.active = a; }
    public Integer getOccupantsCount() { return occupantsCount; }
    public void setOccupantsCount(Integer occupantsCount) { this.occupantsCount = occupantsCount; }
}
