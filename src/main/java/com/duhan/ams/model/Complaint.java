package com.duhan.ams.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "complaints")
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String tenantEmail;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getTenantEmail() { return tenantEmail; }
    public void setTenantEmail(String tenantEmail) { this.tenantEmail = tenantEmail; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Instant getCreatedAt() { return createdAt; }
    @Column(nullable = false, length = 20)
private String status = "OPEN"; // OPEN | RESOLVED

@Column(length = 400)
private String adminNote;

public String getStatus() { return status; }
public void setStatus(String status) { this.status = status; }
public String getAdminNote() { return adminNote; }
public void setAdminNote(String adminNote) { this.adminNote = adminNote; }

}
